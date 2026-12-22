package com.consulthistory.summary.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PersonalInfoMaskerTest {

    @ParameterizedTest
    @CsvSource({
            "010-1234-5678, [전화번호]", "01012345678, [전화번호]", "02 123 4567, [전화번호]", "031-123-4567, [전화번호]",
            "010.1234.5678, [전화번호]", "0505-123-4567, [전화번호]", "050712345678, [전화번호]",
            "+82-10-1234-5678, [전화번호]", "+821012345678, [전화번호]", "+82 010 1234 5678, [전화번호]",
            "02)123-4567, [전화번호]", "(010) 1234-5678, ([전화번호]", "010 - 1234 - 5678, [전화번호]",
            "010–1234–5678, [전화번호]", "+82 (0)10-1234-5678, [전화번호]",
            "900101-1234567, [주민등록번호]", "9001015234567, [주민등록번호]", "900101.1234567, [주민등록번호]",
            "900101 - 1234567, [주민등록번호]", "1234 - 5678 - 9012 - 3456, [카드번호]",
            "1234-5678-9012-3456, [카드번호]", "1234567890123456, [카드번호]", "1234.5678.9012.3456, [카드번호]"
    })
    @DisplayName("전화번호, 주민등록번호, 카드번호를 가린다")
    void masksPersonalInfo(String number, String masked) {
        assertThat(PersonalInfoMasker.mask("번호는 " + number + "입니다", "김민수")).isEqualTo("번호는 " + masked + "입니다");
    }

    @ParameterizedTest
    @CsvSource({
            "김민수, 김민수가 문의함. 김민수 고객에게 안내함., [고객명]가 문의함. [고객명] 고객에게 안내함.",
            "김, 김포 매장을 안내함., 김포 매장을 안내함."
    })
    @DisplayName("상담 내용에 나온 고객명을 가리고, 한 글자 고객명은 그대로 둔다")
    void masksCustomerName(String customerName, String content, String masked) {
        assertThat(PersonalInfoMasker.mask(content, customerName)).isEqualTo(masked);
    }

    @ParameterizedTest
    @ValueSource(strings = {"50,000원", "2026-12-22", "2026.12.22", "1588-1234", "주문번호 12345678901234567890", "인터넷 500M"})
    @DisplayName("금액, 날짜, 더 긴 숫자는 그대로 둔다")
    void keepsOtherNumbers(String text) {
        assertThat(PersonalInfoMasker.mask(text, "김민수")).isEqualTo(text);
    }
}
