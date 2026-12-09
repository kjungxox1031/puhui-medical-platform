public class TokenGen {
    public static void main(String[] args) {
        System.out.println(com.atguigu.yygh.common.util.JwtHelper.createToken(1L, "联调用户"));
    }
}