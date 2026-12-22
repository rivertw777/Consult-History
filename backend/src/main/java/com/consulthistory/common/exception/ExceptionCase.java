package com.consulthistory.common.exception;

import org.springframework.http.HttpStatus;

public interface ExceptionCase {

    HttpStatus getStatus();

    String getMessage();
}
