package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_audit_log")
public class AxAuditLog {
    @TableId
    private String id;
    private Long logTime;
    private String logOperator;
    private String logRole;
    private String logModule;
    private String logAction;
    private String logIp;
    private String logResult;
}
