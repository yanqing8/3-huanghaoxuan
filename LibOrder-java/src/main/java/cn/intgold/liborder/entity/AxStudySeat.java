package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_study_seat")
public class AxStudySeat {
    @TableId
    private String id;
    private String pid;
    private String seatRoomId;
    private String seatLabel;
    private Integer seatSort;
    private Integer seatEnabled;
    private Long seatAddTime;
    private Long seatEditTime;
}
