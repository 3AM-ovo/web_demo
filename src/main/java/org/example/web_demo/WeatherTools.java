package org.example.web_demo;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import tools.jackson.databind.ObjectMapper;
import dev.langchain4j.agent.tool.Tool;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;



public class WeatherTools {
    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeoResponse(List<GeoResult> results) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record GeoResult(double latitude, double longitude) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record WeatherResponse(WeatherCurrent current) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record WeatherCurrent(double temperature_2m, int weather_code) {}


    @Tool("查询指定城市的天气信息，返回温度和天气")
    public String getWeather(String city) throws Exception {
        String encodedCity = URLEncoder.encode(city, StandardCharsets.UTF_8);
        String geoUrl = "https://geocoding-api.open-meteo.com/v1/search?name="
                + encodedCity + "&count=1&language=zh&format=json";

        HttpClient geoClient = HttpClient.newHttpClient();
        HttpRequest geoRequest = HttpRequest.newBuilder()
                .uri(URI.create(geoUrl))
                .GET()
                .build();
        HttpResponse<String> geoResponse = geoClient.send(
                geoRequest, HttpResponse.BodyHandlers.ofString());
        String geoJson = geoResponse.body();

        ObjectMapper mapper = new ObjectMapper();
        GeoResponse geoData = mapper.readValue(geoJson, GeoResponse.class);

        if (geoData.results() == null || geoData.results().isEmpty()){
            return "抱歉，查不到"+city+"这个城市。";
        }

        GeoResult place = geoData.results().get(0);

        String url = "https://api.open-meteo.com/v1/forecast?latitude="
                +place.latitude()
                +"&longitude="
                +place.longitude()
                +"&current=temperature_2m,weather_code&timezone=Asia%2FShanghai";

        // 发请求：url → 输出一段 JSON 字符串
        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();
        HttpResponse<String> response = client.send(
                request, HttpResponse.BodyHandlers.ofString());

        String json = response.body();

        // 解析：JSON 字符串 → 输出 Java 对象 → 取出两个字段
        WeatherResponse data = mapper.readValue(json, WeatherResponse.class);

        double temp = data.current().temperature_2m();
        int code = data.current().weather_code();

        // 代码转人话：80 → "阵雨"
        String desc = switch (code) {
            case 0 -> "晴";
            case 1, 2, 3 -> "多云";
            case 80, 81, 82 -> "阵雨";
            default -> "其他天气";
        };

        // 输出干净的字符串 → 交回框架 → 大脑润色 → println
        return city + "：" + temp + "°C，" + desc;                             // 空2
    }
}
