package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_join")
public class AxJoin {
    @TableId
    private String id;
    private String pid;
    private String joinId;
    private String joinEditAdminId;
    private String joinEditAdminName;
    private Long joinEditAdminTime;
    private Integer joinEditAdminStatus;
    private Integer joinIsAdmin;
    private String joinCode;
    private Integer joinIsCheckin;
    private String joinUserId;
    private String joinMeetId;
    private String joinMeetTitle;
    private String joinMeetDay;
    private String joinMeetTimeStart;
    private String joinMeetTimeEnd;
    private String joinMeetTimeMark;
    private Long joinStartTime;
    private String joinForms;
    private Integer joinStatus;
    private String joinReason;
    private Long joinAddTime;
    private Long joinEditTime;
    private String joinAddIp;
    private String joinEditIp;
}
