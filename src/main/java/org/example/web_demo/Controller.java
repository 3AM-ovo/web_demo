package org.example.web_demo;

import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import java.nio.file.Files;
import java.nio.file.Path;

@RestController
public class Controller {

    // 服务启动时造一次助手，后面所有请求共用
    private final Assistant assistant;
    private final OpenAiChatModel model;              // 空1：类型
    private String facts;                              // 事实清单
    private final Path factsFile = Path.of("facts.txt");      // 空2：文件名


    public Controller() throws Exception{
        this.model = OpenAiChatModel.builder()
                .baseUrl("https://api.deepseek.com")
                .apiKey(System.getenv("DEEPSEEK_API_KEY"))
                .modelName("deepseek-chat")
                .build();

        facts = Files.exists(factsFile)
                ? Files.readString(factsFile)
                : "";

        this.assistant = AiServices.builder(Assistant.class)
                .chatModel(model)
                .tools(new WeatherTools())
                .build();
    }
    @GetMapping(value="/",produces = "text/html;charset=UTF-8")
    public String home(){
        return """
                <!DOCTYPE html>
                <html>
                <head><meta charset="UTF-8"><title>天气查询助手</title></head>
                <body>
                    <h1>天气助手</h1>
                    <form action="/ask" method="get">
                        <input type="text" name="question" placeholder="请输入你的问题">
                        <button type="submit">提问</button>
                    </form>
                </body>
                </html>
                """;
    }

    @GetMapping("/ask")
    public String ask(@RequestParam String question) throws Exception{
        String prompt = "已知事实：\n" + facts + "\n\n用户：" + question;   // 空3
        String answer = assistant.chat(prompt);

        String compressPrompt = "把下面的内容整理成事实清单，每行一条，"
                + "只保留长期有用的信息（姓名、偏好），去掉寒暄和临时问题。"
                + "只输出清单本身。\n"
                + "旧清单：" + facts + "\n"
                + "用户：" + question + "\n"
                + "助手：" + answer;
        facts = model.chat(compressPrompt);                              // 空4
        Files.writeString(factsFile, facts);                                     // 空5

        return """
                <p>%s</p>
                <a href="/">返回，再问一个</a>
                """.formatted(answer);
    }
}
