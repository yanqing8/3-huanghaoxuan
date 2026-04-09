package cn.intgold.liborder.common;

public final class RequestContext {
    private static final ThreadLocal<String> PID = new ThreadLocal<>();
    private static final ThreadLocal<String> OPEN_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> CLIENT_IP = new ThreadLocal<>();

    private RequestContext() {}

    public static void set(String pid, String openId, String clientIp) {
        PID.set(pid);
        OPEN_ID.set(openId);
        CLIENT_IP.set(clientIp);
    }

    public static void clear() {
        PID.remove();
        OPEN_ID.remove();
        CLIENT_IP.remove();
    }

    public static String pid() {
        String p = PID.get();
        return p != null ? p : "A00";
    }

    public static String openId() {
        return OPEN_ID.get();
    }

    public static String clientIp() {
        String ip = CLIENT_IP.get();
        return ip != null ? ip : "0.0.0.0";
    }
}
