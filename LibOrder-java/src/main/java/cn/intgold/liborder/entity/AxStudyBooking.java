package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_study_booking")
public class AxStudyBooking {
    @TableId
    private String id;
    private String pid;
    private String bookUserId;
    private String bookRoomId;
    private String bookRoomTitle;
    private String bookSeatId;
    private String bookSeatLabel;
    private String bookDay;
    private String bookTimeStart;
    private String bookTimeEnd;
    private String bookTimeMark;
    private Long bookStartTime;
    private String bookForms;
    private Integer bookStatus;
    private String bookCode;
    private Long bookAddTime;
    private Long bookEditTime;
    private Long bookVerifyTime;
    private String bookVerifyBy;
    private String bookPayMethod;
    private java.math.BigDecimal bookPayAmount;
    private String bookPayRemark;
    private String bookCancelReason;
    private String bookShopId;
}
