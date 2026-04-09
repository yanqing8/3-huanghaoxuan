package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_log")
public class AxLog {
    @TableId
    private String id;
    private String pid;
    private String logId;
    private String logContent;
    private String logAdminId;
    private String logAdminName;
    private Integer logType;
    private Long logAddTime;
}
