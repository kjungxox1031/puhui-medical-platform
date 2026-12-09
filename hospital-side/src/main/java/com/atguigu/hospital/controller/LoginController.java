package com.atguigu.hospital.controller;

import com.atguigu.hospital.util.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.imageio.ImageIO;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.Map;
import java.util.Random;

/**
 * 医院端登录相关接口：图形验证码、登录、退出
 */
@Controller
public class LoginController {

    private static final String SESSION_VALIDATE_CODE = "LOGIN_VALIDATE_CODE";
    private static final String SESSION_LOGIN_USER = "LOGIN_USER";

    private static final String CODE_CHARS = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    private static final int IMAGE_WIDTH = 100;
    private static final int IMAGE_HEIGHT = 30;
    private static final int CODE_LENGTH = 4;

    @Value("${hospital.login.userName:admin}")
    private String loginUserName;

    @Value("${hospital.login.password:111111}")
    private String loginPassword;

    /**
     * 生成图形验证码，验证码文本保存在会话中，登录时校验
     */
    @GetMapping("/validate/code")
    public void validateCode(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("image/png");
        response.setHeader("Pragma", "no-cache");
        response.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        response.setDateHeader("Expires", 0);

        StringBuilder code = new StringBuilder(CODE_LENGTH);
        Random random = new Random();
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_CHARS.charAt(random.nextInt(CODE_CHARS.length())));
        }
        request.getSession().setAttribute(SESSION_VALIDATE_CODE, code.toString());

        BufferedImage image = new BufferedImage(IMAGE_WIDTH, IMAGE_HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(new Color(245, 245, 245));
        graphics.fillRect(0, 0, IMAGE_WIDTH, IMAGE_HEIGHT);

        //干扰线
        for (int i = 0; i < 6; i++) {
            graphics.setColor(new Color(random.nextInt(200), random.nextInt(200), random.nextInt(200)));
            int x1 = random.nextInt(IMAGE_WIDTH);
            int y1 = random.nextInt(IMAGE_HEIGHT);
            int x2 = random.nextInt(IMAGE_WIDTH);
            int y2 = random.nextInt(IMAGE_HEIGHT);
            graphics.drawLine(x1, y1, x2, y2);
        }

        //验证码字符
        for (int i = 0; i < CODE_LENGTH; i++) {
            graphics.setColor(new Color(random.nextInt(120), random.nextInt(120), random.nextInt(120)));
            graphics.setFont(new Font("Arial", Font.BOLD, 20));
            graphics.drawString(String.valueOf(code.charAt(i)), 12 + i * 20, 22 + random.nextInt(4));
        }

        graphics.dispose();
        ImageIO.write(image, "png", response.getOutputStream());
    }

    /**
     * 登录：校验验证码与账号密码，成功后写入会话
     * 前端 ajax.post 以 application/json 提交，这里用 @RequestBody 接收
     */
    @PostMapping("/login")
    @ResponseBody
    public Result login(@RequestBody Map<String, String> loginForm,
                        HttpServletRequest request) {
        String userName = loginForm.get("userName");
        String password = loginForm.get("password");
        String code = loginForm.get("code");

        HttpSession session = request.getSession();
        Object sessionCode = session.getAttribute(SESSION_VALIDATE_CODE);
        //验证码一次性使用，无论成功失败都清除
        session.removeAttribute(SESSION_VALIDATE_CODE);

        if (sessionCode == null) {
            return Result.fail().message("验证码已失效，请点击图片刷新");
        }
        if (!sessionCode.toString().equalsIgnoreCase(code)) {
            return Result.fail().message("验证码不正确");
        }
        if (!loginUserName.equals(userName) || !loginPassword.equals(password)) {
            return Result.fail().message("用户名或密码不正确");
        }

        session.setAttribute(SESSION_LOGIN_USER, userName);
        return Result.ok();
    }

    /**
     * 退出登录，清除会话并回到登录页
     */
    @GetMapping({"/logout", "/index/logout"})
    public String logout(HttpServletRequest request) {
        request.getSession().invalidate();
        return "redirect:/login";
    }
}