import java.lang.reflect.Method;
public class Check {
    public static void main(String[] a) throws Exception {
        // PR #10 EvidenceVerifier.containsIgnoringWhitespace를 리플렉션으로 그대로 호출
        Class<?> c = Class.forName("com.documind.service.EvidenceVerifier");
        Method m = c.getDeclaredMethod("containsIgnoringWhitespace", String.class, String.class);
        m.setAccessible(true);
        String[][] cases = {
            {"CRLF", "승인 시 7\r\n일 연장할 수 있다", "7일 연장"},
            {"NBSP(U+00A0) 원문", "대출 기간은 1회에 한하여", "대출 기간은 1회에 한하여"},
            {"전각공백(U+3000) 원문", "대출 기간은　1회에 한하여", "대출 기간은 1회에 한하여"},
            {"NBSP 인용문", "대출 기간은 1회에 한하여", "대출 기간은 1회에"},
        };
        for (String[] t : cases) System.out.println(t[0] + " -> " + m.invoke(null, t[1], t[2]));
    }
}
