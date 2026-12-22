package com.consulthistory.summary.service;

import java.util.regex.Pattern;

final class PersonalInfoMasker {

    // 상담 메모에는 02)123-4567, 010 - 1234 - 5678처럼 구분자를 섞어 적는 일이 많다
    private static final String SEPARATOR = "[-–—.() ]{0,3}";
    private static final Pattern CARD_NUMBER = Pattern.compile(
            "(?<!\\d)\\d{4}" + SEPARATOR + "\\d{4}" + SEPARATOR + "\\d{4}" + SEPARATOR + "\\d{4}(?!\\d)");
    private static final Pattern RESIDENT_NUMBER = Pattern.compile(
            "(?<!\\d)\\d{6}" + SEPARATOR + "[1-8]\\d{6}(?!\\d)");
    private static final Pattern PHONE_NUMBER = Pattern.compile(
            "(?<!\\d)(?:\\+82" + SEPARATOR + "0?\\)?\\d{1,2}|050\\d|0\\d{1,2})"
                    + SEPARATOR + "\\d{3,4}" + SEPARATOR + "\\d{4}(?!\\d)");

    private PersonalInfoMasker() {
    }

    static String mask(String content, String customerName) {
        // 한 글자 이름을 바꾸면 그 글자가 든 다른 단어까지 바뀐다
        String masked = customerName.length() < 2 ? content : content.replace(customerName, "[고객명]");
        masked = CARD_NUMBER.matcher(masked).replaceAll("[카드번호]");
        masked = RESIDENT_NUMBER.matcher(masked).replaceAll("[주민등록번호]");
        return PHONE_NUMBER.matcher(masked).replaceAll("[전화번호]");
    }
}
