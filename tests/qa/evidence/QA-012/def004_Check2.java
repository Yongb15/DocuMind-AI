import java.lang.reflect.Method;
public class Check2 {
    public static void main(String[] a) throws Exception {
        // PR #17 EvidenceVerifier.containsIgnoringWhitespace, SummaryService.appearsInText를 리플렉션으로 그대로 호출
        Method ev = Class.forName("com.documind.service.EvidenceVerifier").getDeclaredMethod("containsIgnoringWhitespace", String.class, String.class);
        Method su = Class.forName("com.documind.service.SummaryService").getDeclaredMethod("appearsInText", String.class, String.class);
        ev.setAccessible(true); su.setAccessible(true);
        String[][] cases = {
            {"CRLF", "승인 시 7\r\n일 연장할 수 있다", "7일 연장"},
            {"NBSP(U+00A0) 원문", "대출 기간은 1회에 한하여", "대출 기간은 1회에 한하여"},
            {"전각공백(U+3000) 원문", "대출 기간은　1회에 한하여", "대출 기간은 1회에 한하여"},
            {"NBSP 인용문", "대출 기간은 1회에 한하여", "대출 기간은 1회에"},
            {"원문에 없는 인용(음성)", "대출 기간은 1회에 한하여", "대출 기간은 2회"},
            {"공백만 인용(음성)", "대출 기간은 1회에 한하여", "　  "},
        };
        for (String[] t : cases) System.out.println(t[0] + " -> verifier=" + ev.invoke(null, t[1], t[2]) + " summaryKeyword=" + su.invoke(null, t[1], t[2]));
    }
}
