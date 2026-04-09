package cn.intgold.liborder.util;

import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;

public final class TimeUtil {

    private static final DateTimeFormatter YMD = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter YMDHMS = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter YMDHM = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final AtomicLong ID_SEQ = new AtomicLong(0);

    private TimeUtil() {}

    public static long nowMs() {
        return System.currentTimeMillis();
    }

    public static String timeYmd() {
        return LocalDate.now(ZoneId.systemDefault()).format(YMD);
    }

    /** 将毫秒时间戳格式化为 yyyy-MM-dd */
    public static String timeYmdFromMillis(long ms) {
        return Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate().format(YMD);
    }

    public static String timeYmdHms() {
        return LocalDateTime.now(ZoneId.systemDefault()).format(YMDHMS);
    }

    public static String timeYmdHm() {
        return LocalDateTime.now(ZoneId.systemDefault()).format(YMDHM);
    }

    /** 当前时刻（本地时区）加减若干秒后的日历日期，如明日：timeYmdPlusSeconds(86400) */
    public static String timeYmdPlusSeconds(long stepSeconds) {
        return LocalDateTime.now(ZoneId.systemDefault())
                .plusSeconds(stepSeconds)
                .toLocalDate()
                .format(YMD);
    }

    public static long time2Timestamp(String date) {
        String d = date.trim();
        if (d.length() == 10) {
            d = d + " 00:00:00";
        }
        LocalDateTime ldt = LocalDateTime.parse(d.replace("/", "-"), YMDHMS);
        return ldt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli();
    }

    public static String timestamp2Time(long ms) {
        return timestamp2Time(ms, "Y-M-D h:m");
    }

    public static String timestamp2Time(long ms, String fmt) {
        ZonedDateTime z = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault());
        if ("Y-M-D".equals(fmt)) {
            return z.format(YMD);
        }
        if ("Y-M-D h:m".equals(fmt) || "Y-M-D h:m:s".equals(fmt)) {
            boolean withSec = "Y-M-D h:m:s".equals(fmt);
            DateTimeFormatter f = DateTimeFormatter.ofPattern(withSec ? "yyyy-MM-dd HH:mm:ss" : "yyyy-MM-dd HH:mm");
            return z.format(f);
        }
        return z.format(YMD);
    }

    public static String fmtDateChn(String date) {
        if (date == null || date.isBlank()) {
            return "";
        }
        String d = date.contains(" ") ? date.substring(0, date.indexOf(' ')) : date;
        String[] arr = d.split("-");
        if (arr.length < 3) {
            return date;
        }
        return arr[0] + "年" + Integer.parseInt(arr[1]) + "月" + Integer.parseInt(arr[2]) + "日";
    }

    public static String week(String ymd) {
        LocalDate d = LocalDate.parse(ymd, YMD);
        String[] w = {"日", "一", "二", "三", "四", "五", "六"};
        return "周" + w[d.getDayOfWeek().getValue() % 7];
    }

    public static String makeId() {
        long ms = System.currentTimeMillis();
        String base = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.ofInstant(Instant.ofEpochMilli(ms), ZoneId.systemDefault()));
        int m = (int) (ms % 1000);
        long seq = ID_SEQ.incrementAndGet() % 10000;
        return base + String.format(Locale.ROOT, "%03d", m) + String.format(Locale.ROOT, "%04d", seq);
    }
}
