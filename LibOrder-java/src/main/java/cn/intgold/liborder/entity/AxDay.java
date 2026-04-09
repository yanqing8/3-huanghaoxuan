package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_day")
public class AxDay {
    @TableId
    private String id;
    private String pid;
    private String dayId;
    @TableField("day_meet_id")
    private String dayMeetId;
    @TableField("day_str")
    private String dayStr;
    private String dayDesc;
    @TableField("times_json")
    private String timesJson;
    private Long dayAddTime;
    private Long dayEditTime;
    private String dayAddIp;
    private String dayEditIp;
}
