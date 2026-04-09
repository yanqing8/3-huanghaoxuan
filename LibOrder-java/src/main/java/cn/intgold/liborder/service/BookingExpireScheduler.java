package cn.intgold.liborder.service;

import cn.intgold.liborder.entity.AxStudyBooking;
import cn.intgold.liborder.mapper.AxStudyBookingMapper;
import cn.intgold.liborder.util.TimeUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 每 10 分钟扫描一次，将已过时段但仍为"待到店"(status=1)的预约自动标记为"已过期"(status=20)。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class BookingExpireScheduler {

    private final AxStudyBookingMapper bookingMapper;

    @Scheduled(fixedRate = 10 * 60 * 1000, initialDelay = 60 * 1000)
    public void expireOverdueBookings() {
        String today = TimeUtil.timeYmd();
        String nowTime = TimeUtil.timeYmdHm().substring(11); // "HH:mm"

        // 1) 过去日期的待到店预约
        LambdaQueryWrapper<AxStudyBooking> pastDayQuery = new LambdaQueryWrapper<>();
        pastDayQuery.eq(AxStudyBooking::getBookStatus, 1)
                .lt(AxStudyBooking::getBookDay, today);

        // 2) 今天、但结束时间已过的待到店预约
        LambdaQueryWrapper<AxStudyBooking> todayQuery = new LambdaQueryWrapper<>();
        todayQuery.eq(AxStudyBooking::getBookStatus, 1)
                .eq(AxStudyBooking::getBookDay, today)
                .le(AxStudyBooking::getBookTimeEnd, nowTime);

        List<AxStudyBooking> expired = bookingMapper.selectList(pastDayQuery);
        expired.addAll(bookingMapper.selectList(todayQuery));

        if (expired.isEmpty()) return;

        long now = TimeUtil.nowMs();
        int count = 0;
        for (AxStudyBooking b : expired) {
            b.setBookStatus(20);
            b.setBookEditTime(now);
            bookingMapper.updateById(b);
            count++;
        }
        log.info("[BookingExpire] Marked {} bookings as expired", count);
    }
}
