package dev.wangyunfei.pulseticket.api;

import dev.wangyunfei.pulseticket.event.SoldOutException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(SoldOutException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ErrorResponse soldOut(SoldOutException exception) { return error("SOLD_OUT", exception.getMessage()); }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    ErrorResponse concurrentUpdate() { return error("CONCURRENT_UPDATE", "inventory changed; retry with the same idempotency key"); }

    @ExceptionHandler({IllegalArgumentException.class, MethodArgumentNotValidException.class})
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    ErrorResponse badRequest(Exception exception) { return error("BAD_REQUEST", exception.getMessage()); }

    private ErrorResponse error(String code, String message) { return new ErrorResponse(code, message, Instant.now()); }
    record ErrorResponse(String code, String message, Instant timestamp) {}
}
