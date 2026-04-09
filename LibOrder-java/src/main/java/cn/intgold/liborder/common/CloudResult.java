package cn.intgold.liborder.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CloudResult {
    private int code;
    private String msg;
    private Object data;

    public static CloudResult ok() {
        return new CloudResult(ErrorCodes.SUCC, "ok", null);
    }

    public static CloudResult ok(Object data) {
        return new CloudResult(ErrorCodes.SUCC, "ok", data);
    }

    public static CloudResult logic(String msg) {
        return new CloudResult(ErrorCodes.LOGIC, msg, null);
    }

    public static CloudResult dataError(String msg) {
        return new CloudResult(ErrorCodes.DATA, msg, null);
    }

    public static CloudResult adminError(String msg) {
        return new CloudResult(ErrorCodes.ADMIN_ERROR, msg, null);
    }

    public static CloudResult svr(String msg) {
        return new CloudResult(ErrorCodes.SVR, msg == null || msg.isBlank() ? "服务器繁忙，请稍后再试" : msg, null);
    }
}
