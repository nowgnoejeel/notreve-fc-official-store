package com.notrevefc.store.common;

import java.util.List;

import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/** 오류를 {@code code}가 있는 {@link ProblemDetail}로 응답한다. */
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler
    ProblemDetail handleBusinessException(BusinessException exception) {
        ProblemDetail body = problemDetail(exception.errorCode());
        exception.properties().forEach(body::setProperty);
        return body;
    }

    /** 형식이 깨져 해석할 수 없는 업로드. */
    @ExceptionHandler
    ProblemDetail handleMultipartException(MultipartException exception) {
        return problemDetail(CommonErrorCode.INVALID_INPUT);
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<InvalidField> errors = exception.getFieldErrors().stream()
                .map(error -> new InvalidField(error.getField(), message(error)))
                .toList();
        ProblemDetail body = problemDetail(CommonErrorCode.INVALID_INPUT);
        body.setProperty("errors", errors);
        return handleExceptionInternal(exception, body, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, problemDetail(CommonErrorCode.INVALID_INPUT), headers, status,
                request);
    }

    /** 필요한 헤더가 빠진 요청. */
    @Override
    protected ResponseEntity<Object> handleServletRequestBindingException(ServletRequestBindingException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, problemDetail(CommonErrorCode.INVALID_INPUT), headers, status,
                request);
    }

    /** 필요한 파라미터가 빠진 요청. */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestParameter(
            MissingServletRequestParameterException exception, HttpHeaders headers, HttpStatusCode status,
            WebRequest request) {
        return handleExceptionInternal(exception, problemDetail(CommonErrorCode.INVALID_INPUT), headers, status,
                request);
    }

    /** 보내야 할 파일이 빠진 요청. */
    @Override
    protected ResponseEntity<Object> handleMissingServletRequestPart(MissingServletRequestPartException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, problemDetail(CommonErrorCode.INVALID_INPUT), headers, status,
                request);
    }

    @Override
    protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, problemDetail(CommonErrorCode.FILE_TOO_LARGE), headers, status,
                request);
    }

    /** 숫자 자리에 문자를 넣은 경로나 파라미터. */
    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception,
            HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        return handleExceptionInternal(exception, problemDetail(CommonErrorCode.INVALID_INPUT), headers, status,
                request);
    }

    /** 값을 변환하지 못한 오류의 기본 메시지에는 내부 타입 이름이 있어 보여주지 않는다. */
    private static String message(FieldError error) {
        return error.isBindingFailure() ? CommonErrorCode.INVALID_INPUT.message() : error.getDefaultMessage();
    }

    private static ProblemDetail problemDetail(ErrorCode errorCode) {
        ProblemDetail body = ProblemDetail.forStatusAndDetail(errorCode.status(), errorCode.message());
        body.setProperty("code", errorCode.code());
        return body;
    }

    private record InvalidField(String field, String message) {
    }
}
