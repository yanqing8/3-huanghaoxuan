package cn.intgold.liborder.config;

import cn.intgold.liborder.common.BizException;
import cn.intgold.liborder.common.CloudResult;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(BizException.class)
    public CloudResult biz(BizException e) {
        return new CloudResult(e.getCode(), e.getMessage(), null);
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    public CloudResult valid(Exception e) {
        return CloudResult.dataError("参数错误");
    }

    @ExceptionHandler(Exception.class)
    public CloudResult any(Exception e) {
        log.error("Unhandled", e);
        return CloudResult.svr(null);
    }
}
