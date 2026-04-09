package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_study_room")
public class AxStudyRoom {
    @TableId
    private String id;
    private String pid;
    private String shopId;
    private String roomAdminId;
    private String roomTitle;
    private String roomDesc;
    private String roomContent;
    private String roomStyle;
    private String roomDays;
    private String roomFormSet;
    private Integer roomStatus;
    private Integer roomOrder;
    private Long roomAddTime;
    private Long roomEditTime;
}
