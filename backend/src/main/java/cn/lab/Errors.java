package cn.lab;

import org.springframework.dao.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestControllerAdvice
class Errors {
    @ExceptionHandler(ResponseStatusException.class)
    ResponseEntity<?> business(ResponseStatusException e){
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("message",String.valueOf(e.getReason())));
    }
    @ExceptionHandler({DataIntegrityViolationException.class,ConcurrencyFailureException.class})
    ResponseEntity<?> conflict(Exception e){
        return ResponseEntity.status(409).body(Map.of("message","编号、名称或时段已占用，或存在关联记录，请刷新后检查"));
    }
    @ExceptionHandler(EmptyResultDataAccessException.class)
    ResponseEntity<?> missing(){
        return ResponseEntity.status(404).body(Map.of("message","记录不存在"));
    }
    @ExceptionHandler({IllegalArgumentException.class,java.time.DateTimeException.class})
    ResponseEntity<?> invalid(){
        return ResponseEntity.badRequest().body(Map.of("message","请检查输入的时间和参数"));
    }
}
