package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_meet")
public class AxMeet {
    @TableId
    private String id;
    private String pid;
    private String meetId;
    private String meetAdminId;
    private String meetTitle;
    private String meetContent;
    private String meetDays;
    private String meetTypeId;
    private String meetTypeName;
    private Integer meetIsShowLimit;
    private String meetStyleSet;
    private String meetFormSet;
    private Integer meetStatus;
    private Integer meetOrder;
    private Integer meetViewCnt;
    private Long meetAddTime;
    private Long meetEditTime;
    private String meetAddIp;
    private String meetEditIp;
}
