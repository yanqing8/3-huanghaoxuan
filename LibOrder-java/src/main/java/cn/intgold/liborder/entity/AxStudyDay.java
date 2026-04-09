package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_study_day")
public class AxStudyDay {
    @TableId
    private String id;
    private String pid;
    private String studyDayRoomId;
    private String studyDayStr;
    private String studyDayDesc;
    private String studyTimesJson;
    private Long studyDayAddTime;
    private Long studyDayEditTime;
}
