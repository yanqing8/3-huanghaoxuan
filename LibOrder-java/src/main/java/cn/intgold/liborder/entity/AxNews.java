package cn.intgold.liborder.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("ax_news")
public class AxNews {
    @TableId
    private String id;
    private String pid;
    private String newsId;
    private String newsAdminId;
    private Integer newsType;
    private String newsTitle;
    private String newsDesc;
    private String newsUrl;
    private Integer newsStatus;
    private String newsCateId;
    private String newsCateName;
    private Integer newsOrder;
    private Integer newsHome;
    private String newsContent;
    private Integer newsViewCnt;
    private Integer newsFavCnt;
    private Integer newsCommentCnt;
    private Integer newsLikeCnt;
    private String newsPic;
    private Long newsAddTime;
    private Long newsEditTime;
    private String newsAddIp;
    private String newsEditIp;
}
