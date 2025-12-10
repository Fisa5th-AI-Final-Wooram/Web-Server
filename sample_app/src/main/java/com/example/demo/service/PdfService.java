package com.example.demo.service;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

@Service
public class PdfService {

    private static final Logger logger = LoggerFactory.getLogger(PdfService.class);

    /**
     * 보고서 URL을 실제 브라우저에서 렌더링한 후
     * 탭별로 전체 페이지를 캡처해서 PDF 여러 페이지로 변환합니다.
     *
     * @param reportUrl 예) https://xxx.ngrok-free.dev/report/view/1
     */
    public byte[] convertHtmlToPdf(String reportUrl) throws IOException {
        WebDriver driver = null;
        PDDocument document = null;

        try {
            WebDriverManager.chromedriver().setup();

            ChromeOptions options = new ChromeOptions();
            options.addArguments("--headless");
            options.addArguments("--no-sandbox");
            options.addArguments("--disable-dev-shm-usage");
            options.addArguments("--disable-gpu");
            options.addArguments("--window-size=1200,1600");
            options.addArguments("--hide-scrollbars");
            options.addArguments("--remote-allow-origins=*");

            // 🔴 ngrok 브라우저 경고 우회를 위한 커스텀 User-Agent 추가
            // 일반 브라우저가 아닌 UA 문자열이면 경고 페이지를 건너뛸 수 있음
            options.addArguments("--user-agent=wooram-report-pdf-bot/1.0");

            driver = new ChromeDriver(options);
            driver.manage().window().setSize(new Dimension(1200, 1600));

            logger.info("보고서 URL 로드 시작: {}", reportUrl);
            driver.get(reportUrl);

            WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
            JavascriptExecutor js = (JavascriptExecutor) driver;

            // 페이지 로딩 완료
            wait.until(d -> "complete".equals(
                    js.executeScript("return document.readyState")
            ));

            // Chart.js 로드 대기
            boolean chartJsLoaded = false;
            try {
                for (int i = 0; i < 20; i++) {
                    Object result = js.executeScript("return typeof Chart !== 'undefined'");
                    if (Boolean.TRUE.equals(result)) {
                        chartJsLoaded = true;
                        logger.info("Chart.js가 로드되었습니다.");
                        break;
                    }
                    Thread.sleep(500);
                }
            } catch (Exception e) {
                logger.warn("Chart.js 로드 확인 중 오류, 계속 진행: {}", e.getMessage());
            }

            // chartsData/탭 순회 (한 번씩 렌더링)
            if (chartJsLoaded) {
                try {
                    logger.info("차트 초기 렌더링 준비 중...");

                    Object chartsDataExists = js.executeScript(
                            "return typeof chartsData !== 'undefined' && chartsData !== null;"
                    );

                    if (!Boolean.TRUE.equals(chartsDataExists)) {
                        logger.warn("chartsData가 없습니다. 기본 렌더링만 사용합니다.");
                    } else {
                        Object tabCountObj = js.executeScript(
                                "return document.querySelectorAll('.metric-tab').length;"
                        );
                        int tabCount = (tabCountObj instanceof Number) ? ((Number) tabCountObj).intValue() : 0;
                        logger.info("초기 렌더링용 탭 개수: {}", tabCount);

                        for (int tabIndex = 0; tabIndex < tabCount; tabIndex++) {
                            try {
                                js.executeScript(
                                        "var tabs = document.querySelectorAll('.metric-tab');" +
                                        "if (tabs[" + tabIndex + "]) { tabs[" + tabIndex + "].click(); }"
                                );
                                Thread.sleep(2000);
                            } catch (Exception e) {
                                logger.debug("초기 렌더링 탭 {} 클릭 중 오류: {}", tabIndex, e.getMessage());
                            }
                        }
                    }

                    Thread.sleep(3000);
                } catch (Exception e) {
                    logger.error("차트 초기 렌더링 중 오류 발생", e);
                }
            }

            // 실제 PDF용 캡처: 탭 개수만큼 페이지 생성
            document = new PDDocument();

            Object tabsObj = js.executeScript(
                    "return document.querySelectorAll('.metric-tab').length;"
            );
            int totalTabs = (tabsObj instanceof Number) ? ((Number) tabsObj).intValue() : 0;
            logger.info("PDF 생성용 탭 개수: {}", totalTabs);

            if (totalTabs <= 0) {
                logger.info("탭이 없어 전체 페이지 한 번만 캡처합니다.");
                adjustWindowHeight(driver, js);
                byte[] shot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                addImagePage(document, shot);
            } else {
                for (int tabIndex = 0; tabIndex < totalTabs; tabIndex++) {
                    try {
                        logger.info("탭 {} 선택 후 캡처", tabIndex);

                        js.executeScript(
                                "var tabs = document.querySelectorAll('.metric-tab');" +
                                "if (tabs[" + tabIndex + "]) { tabs[" + tabIndex + "].click(); }"
                        );
                        Thread.sleep(2000);

                        adjustWindowHeight(driver, js);
                        js.executeScript("window.scrollTo(0,0);");
                        Thread.sleep(500);

                        byte[] shot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
                        addImagePage(document, shot);
                    } catch (Exception e) {
                        logger.warn("탭 {} 캡처 중 오류: {}", tabIndex, e.getMessage());
                    }
                }
            }

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            document.save(out);
            byte[] pdfBytes = out.toByteArray();
            logger.info("PDF 변환 완료 (페이지 수: {}) / {} bytes",
                    document.getNumberOfPages(), pdfBytes.length);
            return pdfBytes;

        } catch (Exception e) {
            logger.error("PDF 변환 중 오류 발생", e);
            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            throw new IOException("PDF 변환 중 오류가 발생했습니다: " + e.getMessage(), e);
        } finally {
            if (driver != null) {
                try {
                    driver.quit();
                } catch (Exception e) {
                    logger.warn("WebDriver 종료 중 오류 발생", e);
                }
            }
            if (document != null) {
                try {
                    document.close();
                } catch (Exception e) {
                    logger.warn("PDDocument 종료 중 오류 발생", e);
                }
            }
        }
    }

    private void adjustWindowHeight(WebDriver driver, JavascriptExecutor js) {
        try {
            Object heightResult = js.executeScript(
                "var body = document.body;" +
                "var html = document.documentElement;" +
                "var maxHeight = Math.max(" +
                "  body.scrollHeight, body.offsetHeight," +
                "  html.clientHeight, html.scrollHeight, html.offsetHeight" +
                ");" +
                "return Math.ceil(maxHeight);"
            );

            int height = 1600;
            if (heightResult instanceof Number) {
                height = ((Number) heightResult).intValue();
            }
            height += 150;

            int MIN_HEIGHT = 1600;
            int MAX_HEIGHT = 2600;

            if (height < MIN_HEIGHT) height = MIN_HEIGHT;
            if (height > MAX_HEIGHT) height = MAX_HEIGHT;

            logger.info("창 높이 조정: {}px", height);
            driver.manage().window().setSize(new Dimension(1200, height));
            Thread.sleep(1000);
        } catch (Exception e) {
            logger.warn("창 높이 조정 중 오류: {}", e.getMessage());
        }
    }

    private void addImagePage(PDDocument document, byte[] imageBytes) throws IOException {
        BufferedImage image =
                ImageIO.read(new java.io.ByteArrayInputStream(imageBytes));

        if (image == null) {
            throw new IOException("이미지를 읽을 수 없습니다.");
        }

        float width = image.getWidth();
        float height = image.getHeight();

        float widthPt = width * 72f / 96f;
        float heightPt = height * 72f / 96f;

        PDPage page = new PDPage(new PDRectangle(widthPt, heightPt));
        document.addPage(page);

        PDImageXObject pdImage =
                PDImageXObject.createFromByteArray(document, imageBytes, "screenshot");

        try (PDPageContentStream contentStream =
                     new PDPageContentStream(document, page)) {
            contentStream.drawImage(pdImage, 0, 0, widthPt, heightPt);
        }
    }
}
