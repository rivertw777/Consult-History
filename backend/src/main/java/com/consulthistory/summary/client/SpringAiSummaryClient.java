package com.consulthistory.summary.client;

import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicInvalidDataException;
import com.anthropic.errors.AnthropicServiceException;
import com.anthropic.models.messages.OutputConfig;
import com.consulthistory.summary.domain.SummaryCategory;
import com.consulthistory.summary.domain.SummaryFailureReason;
import com.consulthistory.summary.domain.SummaryProvider;
import com.consulthistory.summary.domain.SummarySentiment;
import com.consulthistory.summary.exception.SummaryFailedException;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.anthropic.AnthropicCacheOptions;
import org.springframework.ai.anthropic.AnthropicCacheStrategy;
import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.FinishReasonCategory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.regex.Pattern;

@Slf4j
@Component
@ConditionalOnProperty(name = "summary.client", havingValue = "anthropic")
class SpringAiSummaryClient implements SummaryClient {

    private static final Pattern CONSULTATION_TAG =
            Pattern.compile("<\\s*/?\\s*consultation[^>]*>", Pattern.CASE_INSENSITIVE);

    private final BeanOutputConverter<Output> converter = new BeanOutputConverter<>(Output.class);
    private final ChatClient chatClient;

    SpringAiSummaryClient(ChatClient.Builder chatClientBuilder,
                          @Value("${spring.ai.anthropic.api-key}") String apiKey,
                          @Value("classpath:prompt/summary-system.txt") Resource systemPrompt) throws IOException {
        if (apiKey.isBlank()) {
            throw new IllegalStateException("ANTHROPIC_API_KEY is required when SUMMARY_CLIENT=anthropic");
        }
        this.chatClient = chatClientBuilder
                .defaultSystem(systemPrompt.getContentAsString(StandardCharsets.UTF_8).strip())
                .defaultOptions(AnthropicChatOptions.builder()
                        .effort(OutputConfig.Effort.LOW)
                        .cacheOptions(AnthropicCacheOptions.builder()
                                .strategy(AnthropicCacheStrategy.SYSTEM_ONLY)
                                .build())
                        .outputSchema(converter.getJsonSchema()))
                .build();
    }

    @Override
    public SummaryResult summarize(String content) {
        long start = System.nanoTime();
        try {
            // entity()는 종료 사유를 확인하기 전에 답을 변환한다
            ChatResponse response = chatClient.prompt()
                    .user("<consultation>\n" + neutralizeTags(content) + "\n</consultation>")
                    .call()
                    .chatResponse();
            return toResult(response, (System.nanoTime() - start) / 1_000_000);
        } catch (AnthropicServiceException e) {
            throw toFailure(e);
        } catch (AnthropicInvalidDataException | JacksonException e) {
            // 예외 메시지에 LLM의 답이 들어 있을 수 있어 예외는 남기지 않는다
            log.warn("LLM response did not match the schema");
            throw new SummaryFailedException(SummaryFailureReason.INVALID_ANSWER);
        } catch (AnthropicException e) {
            log.warn("LLM request failed without a response", e);
            throw new SummaryFailedException(SummaryFailureReason.CONNECTION);
        }
    }

    // 상담 내용이 태그를 닫으면 뒤에 적은 글을 LLM이 지시로 읽을 수 있다
    private static String neutralizeTags(String content) {
        return CONSULTATION_TAG.matcher(content).replaceAll("[consultation]");
    }

    private static SummaryFailedException toFailure(AnthropicServiceException e) {
        int status = e.statusCode();
        if (status == 429) {
            log.warn("LLM request was rate limited", e);
            return new SummaryFailedException(SummaryFailureReason.RATE_LIMITED, retryAfter(e));
        }
        if (status >= 500 || status == 408 || status == 409) {
            log.warn("LLM request failed with status={}", status, e);
            return new SummaryFailedException(SummaryFailureReason.PROVIDER_ERROR, retryAfter(e));
        }
        log.error("LLM request was refused with status={}, check the API key and settings", status, e);
        return new SummaryFailedException(SummaryFailureReason.REQUEST_REJECTED);
    }

    // 초가 아닌 날짜로 오면 무시하고 기본 간격으로 재시도한다
    private static Duration retryAfter(AnthropicServiceException e) {
        return e.headers().values("retry-after").stream()
                .filter(value -> value.matches("\\d{1,9}"))
                .findFirst()
                .map(value -> Duration.ofSeconds(Long.parseLong(value)))
                .orElse(Duration.ZERO);
    }

    private SummaryResult toResult(ChatResponse response, long elapsedMs) {
        Generation generation = response.getResult();
        if (generation == null) {
            // 답이 비어 있으면 Spring AI가 종료 사유도 버려 스키마 불일치인지 알 수 없다
            log.warn("LLM responded without content");
            throw new SummaryFailedException(SummaryFailureReason.INVALID_ANSWER);
        }
        ChatResponseMetadata metadata = response.getMetadata();
        String stopReason = generation.getMetadata().getFinishReason();
        Usage usage = metadata.getUsage();
        log.info("LLM responded: model={}, stopReason={}, inputTokens={}, cacheReadTokens={}, cacheWriteTokens={}, "
                        + "outputTokens={}, elapsedMs={}",
                metadata.getModel(), stopReason, usage.getPromptTokens(), usage.getCacheReadInputTokens(),
                usage.getCacheWriteInputTokens(), usage.getCompletionTokens(), elapsedMs);
        // 거절이나 길이 초과와 달리 다시 요청하면 맞을 수 있다
        if ("schema_enforcement_failed".equalsIgnoreCase(stopReason)) {
            log.warn("LLM could not match the schema");
            throw new SummaryFailedException(SummaryFailureReason.INVALID_ANSWER);
        }
        // 거절되거나 잘린 답도 HTTP 200으로 온다
        if (generation.getMetadata().getFinishReasonCategory() != FinishReasonCategory.COMPLETED) {
            log.warn("LLM stopped before finishing the summary");
            throw new SummaryFailedException(SummaryFailureReason.UNFINISHED_ANSWER);
        }
        String answer = generation.getOutput().getText();
        Output output = converter.convert(answer == null ? "" : answer);
        return SummaryResult.of(Arrays.asList(output.line1(), output.line2(), output.line3()),
                output.category(), output.sentiment(),
                SummaryProvider.ANTHROPIC, metadata.getModel());
    }

    // 배열로 받으면 LLM이 4줄 이상 답할 수 있고, 스키마로 개수를 제한할 수 없다
    // 순서를 정하지 않으면 Spring AI가 이름순으로 바꿔 LLM이 요약하기 전에 감정부터 고른다
    // complaint는 저장하지 않지만, 없애면 LLM이 요약에서 고객의 불만을 빠뜨린다
    @JsonPropertyOrder({"complaint", "line1", "line2", "line3", "category", "sentiment"})
    record Output(String complaint, String line1, String line2, String line3,
                  SummaryCategory category, SummarySentiment sentiment) {
    }
}
