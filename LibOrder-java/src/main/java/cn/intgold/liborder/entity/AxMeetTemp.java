package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_meet_temp")
public class AxMeetTemp {
    @TableId
    private String id;
    private String pid;
    private String tempName;
    private String tempTimes;
    private Long tempAddTime;
    private Long tempEditTime;
}
