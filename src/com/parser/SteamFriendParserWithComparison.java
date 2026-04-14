package com.parser;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.entity.AppConfig;
import com.entity.FileInfo;
import com.entity.FriendInfo;
import com.entity.NameChangeInfo;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.Proxy;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class SteamFriendParserWithComparison {
	
	
    final static String CONFIG_FILE_PATH = System.getProperty("user.home") +  File.separator + ".steam_friend_parser_config.json";
    static AppConfig appConfig = new AppConfig();
    
    
    // 代理配置
    private static Proxy currentProxy = Proxy.NO_PROXY;
    private static String proxyHost = "";
    private static int proxyPort = 0;
	/**
	 * 显示配置管理界面
	 */
	public static void showConfigDialog() {
	    JFrame configFrame = new JFrame("程序配置");
	    configFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
	    configFrame.setSize(500, 400);
	    configFrame.setLocationRelativeTo(null);
	    
	    JPanel panel = new JPanel(new GridLayout(6, 2, 10, 10));
	    panel.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
	    
	    // 添加配置项编辑控件
	    // SteamID
	    panel.add(new JLabel("默认 SteamID:"));
	    JTextField steamIdField = new JTextField(appConfig.getSteamId());
	    panel.add(steamIdField);
	    
	    // 保存路径
	    panel.add(new JLabel("默认保存路径:"));
	    JTextField savePathField = new JTextField(appConfig.getDefaultSavePath());
	    panel.add(savePathField);
	    
	    // 打开路径
	    panel.add(new JLabel("默认打开路径:"));
	    JTextField openPathField = new JTextField(appConfig.getDefaultOpenPath());
	    panel.add(openPathField);
	    
	    // 保存按钮
	    JButton saveButton = new JButton("保存配置");
	    saveButton.addActionListener(_ -> {
	        appConfig.setSteamId(steamIdField.getText());
	        appConfig.setDefaultSavePath(savePathField.getText());
	        appConfig.setDefaultOpenPath(openPathField.getText());
	        saveConfig();
	        JOptionPane.showMessageDialog(configFrame, "配置已保存", "成功", JOptionPane.INFORMATION_MESSAGE);
	        configFrame.dispose();
	    });
	    
	    panel.add(new JLabel());
	    panel.add(saveButton);
	    
	    configFrame.add(panel);
	    configFrame.setVisible(true);
	}
    
    /**
     * 加载配置文件
     */
    private static void loadConfig() {
        File configFile = new File(CONFIG_FILE_PATH);
        if (!configFile.exists()) {
            saveConfig(); // 创建默认配置文件
            return;
        }
        
        try (FileReader reader = new FileReader(configFile)) {
            // 使用简单的JSON解析（可以替换为Jackson/Gson）
            StringBuilder jsonBuilder = new StringBuilder();
            char[] buffer = new char[1024];
            int length;
            while ((length = reader.read(buffer)) != -1) {
                jsonBuilder.append(buffer, 0, length);
            }
            
            String json = jsonBuilder.toString();
            parseConfigFromJson(json);
            
        } catch (Exception e) {
            System.err.println("加载配置文件失败，使用默认配置: " + e.getMessage());
        }
    }

    /**
     * 保存配置文件
     */
    private static void saveConfig() {
        try (FileWriter writer = new FileWriter(CONFIG_FILE_PATH)) {
            String json = convertConfigToJson();
            writer.write(json);
        } catch (Exception e) {
            System.err.println("保存配置文件失败: " + e.getMessage());
        }
    }
    private static void parseConfigFromJson(String json) {
        try {
            if (json.contains("\"steamId\":")) {
                appConfig.setSteamId(extractJsonValue(json, "steamId"));
            }
            if (json.contains("\"defaultSavePath\":")) {
                appConfig.setDefaultSavePath(extractJsonValue(json, "defaultSavePath"));
            }
            if (json.contains("\"defaultOpenPath\":")) {
                appConfig.setDefaultOpenPath(extractJsonValue(json, "defaultOpenPath"));
            }
            if (json.contains("\"proxyHost\":")) {
                appConfig.setProxyHost(extractJsonValue(json, "proxyHost"));
            }
            if (json.contains("\"proxyPort\":")) {
                try {
                    appConfig.setProxyPort(Integer.parseInt(extractJsonValue(json, "proxyPort")));
                } catch (NumberFormatException e) {
                    appConfig.setProxyPort(0);
                }
            }
            if (json.contains("\"proxyType\":")) {
                appConfig.setProxyType(extractJsonValue(json, "proxyType"));
            }
        } catch (Exception e) {
            System.err.println("解析配置文件失败: " + e.getMessage());
        }
    }

    /**
     * 提取JSON值
     */
    private static String extractJsonValue(String json, String key) {
        String searchKey = "\"" + key + "\":";
        int startIndex = json.indexOf(searchKey);
        if (startIndex == -1) return "";
        
        startIndex += searchKey.length();
        int endIndex = json.indexOf(",", startIndex);
        if (endIndex == -1) endIndex = json.indexOf("}", startIndex);
        if (endIndex == -1) return "";
        
        String value = json.substring(startIndex, endIndex).trim();
        if (value.startsWith("\"") && value.endsWith("\"")) {
            value = value.substring(1, value.length() - 1);
        }
        return value;
    }

    /**
     * 转换为JSON字符串
     */
    private static String convertConfigToJson() {
        return String.format(
            "{\n" +
            "  \"steamId\": \"%s\",\n" +
            "  \"defaultSavePath\": \"%s\",\n" +
            "  \"defaultOpenPath\": \"%s\",\n" +
            "  \"proxyHost\": \"%s\",\n" +
            "  \"proxyPort\": %d,\n" +
            "  \"proxyType\": \"%s\"\n" +
            "}",
            appConfig.getSteamId(),
            appConfig.getDefaultSavePath().replace("\\", "\\\\"),
            appConfig.getDefaultOpenPath().replace("\\", "\\\\"),
            appConfig.getProxyHost(),
            appConfig.getProxyPort(),
            appConfig.getProxyType()
        );
    }
    
    /**
     * 创建主菜单界面 - 黑色主题
     */
    public static void createMainMenu() {
        JFrame mainFrame = new JFrame("Steam 好友列表分析工具");
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setSize(500, 400);
        mainFrame.setLocationRelativeTo(null);
        mainFrame.setLayout(new BorderLayout());
        
        // 设置背景色
        mainFrame.getContentPane().setBackground(Color.BLACK);
        
        // 标题
        JLabel titleLabel = new JLabel("Steam 好友列表分析工具", JLabel.CENTER);
        titleLabel.setFont(new Font("微软雅黑", Font.BOLD, 20));
        titleLabel.setForeground(Color.WHITE);
        titleLabel.setBorder(BorderFactory.createEmptyBorder(20, 0, 30, 0));
        
        // 按钮面板
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new GridLayout(3, 1, 10, 10));
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(0, 50, 30, 50));
        buttonPanel.setBackground(Color.BLACK);
        
        JButton parseHtmlButton = new JButton("选择 HTML 文件并解析");
        parseHtmlButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        parseHtmlButton.setPreferredSize(new Dimension(300, 50));
        parseHtmlButton.setBackground(new Color(50, 50, 50));
        parseHtmlButton.setForeground(Color.WHITE);
        parseHtmlButton.setFocusPainted(false);
        parseHtmlButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton webParseButton = new JButton("通过网页获取好友列表");
        webParseButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        webParseButton.setPreferredSize(new Dimension(300, 50));
        webParseButton.setBackground(new Color(50, 50, 50));
        webParseButton.setForeground(Color.WHITE);
        webParseButton.setFocusPainted(false);
        webParseButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton compareButton = new JButton("对比好友列表");
        compareButton.setFont(new Font("微软雅黑", Font.PLAIN, 14));
        compareButton.setPreferredSize(new Dimension(300, 50));
        compareButton.setBackground(new Color(50, 50, 50));
        compareButton.setForeground(Color.WHITE);
        compareButton.setFocusPainted(false);
        compareButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        // 按钮事件
        parseHtmlButton.addActionListener(_ -> {
            mainFrame.dispose();
            parseHtmlFile();
        });
        
        webParseButton.addActionListener(_ -> {
            mainFrame.dispose();
            showWebParseDialog();
        });
        
        compareButton.addActionListener(_ -> {
            mainFrame.dispose();
            compareFriendFiles();
        });
        
        buttonPanel.add(parseHtmlButton);
        buttonPanel.add(webParseButton);
        buttonPanel.add(compareButton);
        
        // 版本信息
        JLabel versionLabel = new JLabel("版本 1.3", JLabel.CENTER);
        versionLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        versionLabel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        versionLabel.setForeground(Color.GRAY);
        
        mainFrame.add(titleLabel, BorderLayout.NORTH);
        mainFrame.add(buttonPanel, BorderLayout.CENTER);
        mainFrame.add(versionLabel, BorderLayout.SOUTH);
        
        mainFrame.setVisible(true);
    }
    
    /**
     * 显示网页获取对话框 - 黑色主题
     */
    public static void showWebParseDialog() {
        JFrame webFrame = new JFrame("通过网页获取好友列表");
        webFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        webFrame.setSize(600, 650);
        webFrame.setLocationRelativeTo(null);
        webFrame.setLayout(new BorderLayout());
        
        // 设置背景色
        webFrame.getContentPane().setBackground(Color.BLACK);

        // 说明面板
        JPanel instructionPanel = new JPanel();
        instructionPanel.setLayout(new BorderLayout());
        instructionPanel.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        instructionPanel.setBackground(Color.BLACK);

        JTextArea instructionArea = new JTextArea();
        instructionArea.setEditable(false);
        instructionArea.setLineWrap(true);
        instructionArea.setWrapStyleWord(true);
        instructionArea.setBackground(Color.BLACK);
        instructionArea.setForeground(Color.WHITE);
        instructionArea.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        instructionArea.setText("使用说明：\n" +
                "1. 配置代理（如需要）\n" +
                "2. 在下方输入 SteamID（64位格式）\n" +
                "3. 选择获取方式：\n" +
                "   - 手动复制：打开网页，按弹出的提示内容操作\n" +
                "   - 自动获取：程序自动抓取网页内容（推荐）\n" +
                "4. 程序会自动解析好友列表");

        instructionPanel.add(new JScrollPane(instructionArea), BorderLayout.CENTER);

        // 代理设置面板
        JPanel proxyPanel = new JPanel();
        proxyPanel.setLayout(new BorderLayout(10, 10));
        proxyPanel.setBorder(BorderFactory.createTitledBorder("代理设置 (可选)"));
        proxyPanel.setBackground(new Color(30, 30, 30));
        // 设置标题颜色
        ((javax.swing.border.TitledBorder) proxyPanel.getBorder()).setTitleColor(Color.WHITE);

        // 代理配置区域
        JPanel proxyConfigPanel = new JPanel();
        proxyConfigPanel.setLayout(new GridBagLayout());
        proxyConfigPanel.setBackground(new Color(30, 30, 30));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.insets = new Insets(5, 5, 5, 5);

        // 第一行：代理类型和地址
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0.3;
        JLabel proxyTypeLabel = new JLabel("代理类型:");
        proxyTypeLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        proxyTypeLabel.setForeground(Color.WHITE);
        proxyConfigPanel.add(proxyTypeLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        JComboBox<String> proxyTypeCombo = new JComboBox<>(new String[]{"HTTP", "SOCKS"});
        proxyTypeCombo.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        proxyTypeCombo.setBackground(new Color(60, 60, 60));
        proxyTypeCombo.setForeground(Color.WHITE);
        proxyConfigPanel.add(proxyTypeCombo, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.3;
        JLabel proxyHostLabel = new JLabel("地址:");
        proxyHostLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        proxyHostLabel.setForeground(Color.WHITE);
        proxyConfigPanel.add(proxyHostLabel, gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.7;
        JTextField proxyHostField = new JTextField();
        proxyHostField.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        proxyHostField.setBackground(new Color(60, 60, 60));
        proxyHostField.setForeground(Color.WHITE);
        proxyHostField.setCaretColor(Color.WHITE);
        proxyHostField.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        proxyHostField.setToolTipText("例如: 127.0.0.1 或 proxy.example.com");
        proxyConfigPanel.add(proxyHostField, gbc);

        // 第二行：端口和按钮
        gbc.gridx = 0;
        gbc.gridy = 1;
        gbc.weightx = 0.3;
        JLabel proxyPortLabel = new JLabel("端口:");
        proxyPortLabel.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        proxyPortLabel.setForeground(Color.WHITE);
        proxyConfigPanel.add(proxyPortLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 0.7;
        JTextField proxyPortField = new JTextField();
        proxyPortField.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        proxyPortField.setBackground(new Color(60, 60, 60));
        proxyPortField.setForeground(Color.WHITE);
        proxyPortField.setCaretColor(Color.WHITE);
        proxyPortField.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        proxyPortField.setToolTipText("例如: 1080 或 8080");
        proxyConfigPanel.add(proxyPortField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0.5;
        JButton testProxyButton = new JButton("测试连接");
        testProxyButton.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        testProxyButton.setBackground(new Color(70, 130, 180));
        testProxyButton.setForeground(Color.WHITE);
        testProxyButton.setFocusPainted(false);
        testProxyButton.setBorder(BorderFactory.createLineBorder(new Color(100, 150, 200)));
        proxyConfigPanel.add(testProxyButton, gbc);

        gbc.gridx = 3;
        gbc.weightx = 0.5;
        JButton clearProxyButton = new JButton("清除代理");
        clearProxyButton.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        clearProxyButton.setBackground(new Color(100, 100, 100));
        clearProxyButton.setForeground(Color.WHITE);
        clearProxyButton.setFocusPainted(false);
        clearProxyButton.setBorder(BorderFactory.createLineBorder(new Color(130, 130, 130)));
        proxyConfigPanel.add(clearProxyButton, gbc);

        // 代理状态显示
        JPanel proxyStatusPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        proxyStatusPanel.setBackground(new Color(30, 30, 30));
        JLabel proxyStatusLabel = new JLabel("当前状态: 未配置代理");
        proxyStatusLabel.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        proxyStatusLabel.setForeground(Color.GRAY);
        proxyStatusPanel.add(proxyStatusLabel);

        // 将配置和状态面板添加到主代理面板
        proxyPanel.add(proxyConfigPanel, BorderLayout.CENTER);
        proxyPanel.add(proxyStatusPanel, BorderLayout.SOUTH);

        // 输入面板
        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new GridBagLayout());
        inputPanel.setBorder(BorderFactory.createEmptyBorder(15, 20, 15, 20));
        inputPanel.setBackground(Color.BLACK);

        GridBagConstraints gbc2 = new GridBagConstraints();
        gbc2.fill = GridBagConstraints.HORIZONTAL;
        gbc2.insets = new Insets(8, 8, 8, 8);

        // SteamID 输入
        gbc2.gridx = 0;
        gbc2.gridy = 0;
        gbc2.weightx = 0.3;
        JLabel steamIdLabel = new JLabel("SteamID (64位):");
        steamIdLabel.setFont(new Font("微软雅黑", Font.BOLD, 12));
        steamIdLabel.setForeground(Color.WHITE);
        inputPanel.add(steamIdLabel, gbc2);

        gbc2.gridx = 1;
        gbc2.gridy = 0;
        gbc2.weightx = 0.7;
        JTextField steamIdField = new JTextField();
        steamIdField.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        steamIdField.setBackground(new Color(60, 60, 60));
        steamIdField.setForeground(Color.WHITE);
        steamIdField.setCaretColor(Color.WHITE);
        steamIdField.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        steamIdField.setText(appConfig.getSteamId());
        inputPanel.add(steamIdField, gbc2);

        // 按钮行1
        gbc2.gridx = 0;
        gbc2.gridy = 1;
        gbc2.gridwidth = 2;
        gbc2.weightx = 1.0;
        JButton autoFetchButton = new JButton("自动获取（可能需要代理）");
        autoFetchButton.setFont(new Font("微软雅黑", Font.BOLD, 13));
        autoFetchButton.setBackground(new Color(34, 139, 34));
        autoFetchButton.setForeground(Color.WHITE);
        autoFetchButton.setFocusPainted(false);
        autoFetchButton.setBorder(BorderFactory.createLineBorder(new Color(50, 180, 50)));
        autoFetchButton.setPreferredSize(new Dimension(200, 35));
        inputPanel.add(autoFetchButton, gbc2);

        // 按钮行2
        JPanel manualButtonsPanel = new JPanel(new GridLayout(1, 2, 10, 0));
        manualButtonsPanel.setBackground(Color.BLACK);

        JButton openWebButton = new JButton("打开网页");
        openWebButton.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        openWebButton.setBackground(new Color(70, 130, 180));
        openWebButton.setForeground(Color.WHITE);
        openWebButton.setFocusPainted(false);
        openWebButton.setBorder(BorderFactory.createLineBorder(new Color(100, 150, 200)));

        JButton pasteButton = new JButton("粘贴HTML");
        pasteButton.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        pasteButton.setBackground(new Color(70, 130, 180));
        pasteButton.setForeground(Color.WHITE);
        pasteButton.setFocusPainted(false);
        pasteButton.setBorder(BorderFactory.createLineBorder(new Color(100, 150, 200)));

        manualButtonsPanel.add(openWebButton);
        manualButtonsPanel.add(pasteButton);

        gbc2.gridx = 0;
        gbc2.gridy = 2;
        gbc2.gridwidth = 2;
        inputPanel.add(manualButtonsPanel, gbc2);

        // 按钮面板
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));
        buttonPanel.setBackground(Color.BLACK);
        JButton backButton = new JButton("返回主菜单");
        backButton.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        backButton.setBackground(new Color(50, 50, 50));
        backButton.setForeground(Color.WHITE);
        backButton.setFocusPainted(false);
        backButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        backButton.addActionListener(_ -> {
            webFrame.dispose();
            createMainMenu();
        });
        buttonPanel.add(backButton);

        // 代理按钮事件
        testProxyButton.addActionListener(_ -> {
            String host = proxyHostField.getText().trim();
            String portStr = proxyPortField.getText().trim();
            String type = (String) proxyTypeCombo.getSelectedItem();

            if (host.isEmpty() || portStr.isEmpty()) {
                JOptionPane.showMessageDialog(webFrame, "请填写代理地址和端口", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            try {
                int port = Integer.parseInt(portStr);
                if (port < 1 || port > 65535) {
                    JOptionPane.showMessageDialog(webFrame, "端口号必须在1-65535之间", "错误", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                // 测试代理连接
                testProxyConnection(host, port, type, webFrame, proxyStatusLabel);

            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(webFrame, "端口号必须是数字", "错误", JOptionPane.ERROR_MESSAGE);
            }
        });

        clearProxyButton.addActionListener(_ -> {
            proxyHostField.setText("");
            proxyPortField.setText("");
            currentProxy = Proxy.NO_PROXY;
            proxyStatusLabel.setText("当前状态: 未配置代理");
            proxyStatusLabel.setForeground(Color.GRAY);
            JOptionPane.showMessageDialog(webFrame, "代理设置已清除", "提示", JOptionPane.INFORMATION_MESSAGE);
        });

        // 其他按钮事件
        openWebButton.addActionListener(_ -> {
            String steamId = steamIdField.getText().trim();
            if (steamId.isEmpty()) {
                JOptionPane.showMessageDialog(webFrame, "请输入SteamID", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!isValidSteamId(steamId)) {
                JOptionPane.showMessageDialog(webFrame, 
                    "SteamID格式不正确，应为17位数字\n示例: 11111111111111111", 
                    "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            openWebPage(steamId);
        });

        pasteButton.addActionListener(_ -> {
            String steamId = steamIdField.getText().trim();
            if (steamId.isEmpty()) {
                JOptionPane.showMessageDialog(webFrame, "请输入SteamID", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String htmlContent = getClipboardContent();
            if (htmlContent == null || htmlContent.isEmpty()) {
                JOptionPane.showMessageDialog(webFrame, 
                    "剪贴板中没有内容或内容为空\n请先复制网页内容", 
                    "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            parseAndDisplayResults(htmlContent, webFrame);
        });

        autoFetchButton.addActionListener(_ -> {
            String steamId = steamIdField.getText().trim();
            if (steamId.isEmpty()) {
                JOptionPane.showMessageDialog(webFrame, "请输入SteamID", "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            if (!isValidSteamId(steamId)) {
                JOptionPane.showMessageDialog(webFrame, 
                    "SteamID格式不正确，应为17位数字\n示例: 11111111111111111", 
                    "错误", JOptionPane.ERROR_MESSAGE);
                return;
            }

            autoFetchWebContent(steamId, webFrame);
        });

        // 布局
        JPanel contentPanel = new JPanel();
        contentPanel.setLayout(new BorderLayout(0, 10));
        contentPanel.setBackground(Color.BLACK);
        contentPanel.add(instructionPanel, BorderLayout.NORTH);
        contentPanel.add(proxyPanel, BorderLayout.CENTER);
        contentPanel.add(inputPanel, BorderLayout.SOUTH);

        webFrame.add(contentPanel, BorderLayout.CENTER);
        webFrame.add(buttonPanel, BorderLayout.SOUTH);

        webFrame.setVisible(true);
    }
    
    /**
     * 测试代理连接
     */
    /**
     * 测试代理连接
     */
    private static void testProxyConnection(String host, int port, String type, JFrame parentFrame, JLabel statusLabel) {
        ProgressMonitor progressMonitor = new ProgressMonitor(parentFrame, 
            "正在测试代理连接...", "连接代理服务器", 0, 100);
        
        new Thread(() -> {
            try {
                progressMonitor.setProgress(10);
                
                // 创建代理
                Proxy.Type proxyType = type.equals("SOCKS") ? Proxy.Type.SOCKS : Proxy.Type.HTTP;
                Proxy proxy = new Proxy(proxyType, new InetSocketAddress(host, port));
                
                progressMonitor.setNote("正在测试代理服务器连接...");
                progressMonitor.setProgress(30);
                
                // 测试连接（使用一个简单的网站）
                Document doc = Jsoup.connect("http://httpbin.org/ip")
                    .proxy(proxy)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .timeout(15000)
                    .ignoreContentType(true)
                    .get();
                
                progressMonitor.setNote("验证代理响应...");
                progressMonitor.setProgress(70);
                
                // 检查响应内容
                String response = doc.text();
                boolean isSuccess = response.contains("origin") || response.contains(host);
                
                if (!isSuccess) {
                    throw new Exception("代理响应验证失败");
                }
                
                progressMonitor.setProgress(100);
                progressMonitor.close();
                
                // 更新代理配置
                currentProxy = proxy;
                proxyHost = host;
                proxyPort = port;
                // 更新应用配置
                appConfig.setProxyHost(host);
                appConfig.setProxyPort(port);
                appConfig.setProxyType(type);
                saveConfig();
                
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText(">> 当前状态: " + host + ":" + port + " (" + type + ") - 连接正常");
                    statusLabel.setForeground(new Color(0, 128, 0)); // 绿色
                    JOptionPane.showMessageDialog(parentFrame, 
                        "代理连接测试成功！\n\n" +
                        "代理服务器: " + host + ":" + port + "\n" +
                        "代理类型: " + type + "\n" +
                        "响应时间: 正常\n\n" +
                        "自动获取功能将使用此代理设置",
                        "测试成功", JOptionPane.INFORMATION_MESSAGE);
                });
                
            } catch (Exception e) {
                progressMonitor.close();
                
                // 重置代理配置
                currentProxy = Proxy.NO_PROXY;
                proxyHost = "";
                proxyPort = 0;
                
                // 更新应用配置
                appConfig.setProxyHost("");
                appConfig.setProxyPort(0);
                saveConfig();
                
                String errorMessage = e.getMessage();
                String detailedError;
                
                if (errorMessage.contains("Connection refused") || errorMessage.contains("connect")) {
                    detailedError = "无法连接到代理服务器\n\n" +
                                  "可能的原因：\n" +
                                  "• 代理服务器地址或端口错误\n" +
                                  "• 代理服务未启动\n" +
                                  "• 防火墙阻止连接\n" +
                                  "• 网络不可达";
                } else if (errorMessage.contains("timeout") || errorMessage.contains("Read timed out")) {
                    detailedError = "代理连接超时\n\n" +
                                  "可能的原因：\n" +
                                  "• 代理服务器响应缓慢\n" +
                                  "• 网络延迟过高\n" +
                                  "• 代理服务器繁忙";
                } else if (errorMessage.contains("UnknownHost")) {
                    detailedError = "无法解析代理服务器地址\n\n" +
                                  "请检查代理地址是否正确：\n" +
                                  "• " + host;
                } else if (errorMessage.contains("response") || errorMessage.contains("验证")) {
                    detailedError = "代理响应异常\n\n" +
                                  "代理服务器已连接，但返回了异常响应\n" +
                                  "可能需要认证或代理配置不正确";
                } else {
                    detailedError = "代理测试失败: " + errorMessage;
                }
                
                SwingUtilities.invokeLater(() -> {
                    statusLabel.setText("❌ 当前状态: 代理测试失败");
                    statusLabel.setForeground(Color.RED);
                    
                    JTextArea errorArea = new JTextArea(detailedError);
                    errorArea.setEditable(false);
                    errorArea.setLineWrap(true);
                    errorArea.setWrapStyleWord(true);
                    errorArea.setBackground(parentFrame.getBackground());
                    errorArea.setFont(new Font("微软雅黑", Font.PLAIN, 12));
                    
                    JScrollPane scrollPane = new JScrollPane(errorArea);
                    scrollPane.setPreferredSize(new Dimension(450, 200));
                    
                    JOptionPane.showMessageDialog(parentFrame, scrollPane, 
                        "代理测试失败", JOptionPane.ERROR_MESSAGE);
                });
            }
        }).start();
    }
    
    /**
     * 自动获取网页内容
     */
    private static void autoFetchWebContent(String steamId, JFrame parentFrame) {
        ProgressMonitor progressMonitor = new ProgressMonitor(parentFrame, 
            "正在自动获取好友列表...", "连接Steam服务器", 0, 100);
        
        new Thread(() -> {
            try {
                progressMonitor.setProgress(10);
                
                String url = "https://steamcommunity.com/profiles/" + steamId + "/friends/";
                
                // 显示代理信息
                String proxyInfo = currentProxy == Proxy.NO_PROXY ? 
                    "无代理" : "使用代理: " + proxyHost + ":" + proxyPort;
                progressMonitor.setNote("正在连接: " + url + " [" + proxyInfo + "]");
                progressMonitor.setProgress(30);
                
                // 使用改进的请求配置
                String htmlContent = fetchWithRetry(url, progressMonitor);
                
                if (htmlContent == null) {
                    progressMonitor.close();
                    SwingUtilities.invokeLater(() -> {
                        String message = "自动获取失败";
                        if (currentProxy != Proxy.NO_PROXY) {
                            message += "（使用代理: " + proxyHost + ":" + proxyPort + "）";
                        }
                        message += "\n\n建议使用手动复制方式";
                        
                        JOptionPane.showMessageDialog(parentFrame, message, 
                            "获取失败", JOptionPane.WARNING_MESSAGE);
                    });
                    return;
                }
                
                progressMonitor.setNote("解析完成！");
                progressMonitor.setProgress(100);
                
                progressMonitor.close();
                
                SwingUtilities.invokeLater(() -> {
                    parseAndDisplayResults(htmlContent, parentFrame);
                });
                
            } catch (Exception e) {
                progressMonitor.close();
                handleFetchError(e, parentFrame);
            }
        }).start();
    }
    
    /**
     * 带重试机制的网页获取
     */
    private static String fetchWithRetry(String url, ProgressMonitor progressMonitor) {
        int maxRetries = 2;
        int retryDelay = 3000; // 3秒
        
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                if (attempt > 0) {
                    progressMonitor.setNote("第 " + (attempt + 1) + " 次尝试连接...");
                    Thread.sleep(retryDelay);
                }
                
                // 使用不同的UserAgent和配置
                String userAgent = getRandomUserAgent();
                
                Connection connection = Jsoup.connect(url)
                    .userAgent(userAgent)
                    .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,image/webp,*/*;q=0.8")
                    .header("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.8")
                    .header("Accept-Encoding", "gzip, deflate, br")
                    .header("Connection", "keep-alive")
                    .header("Upgrade-Insecure-Requests", "1")
                    .timeout(30000)
                    .ignoreContentType(true)
                    .followRedirects(true);
                
                // 设置代理
                if (currentProxy != Proxy.NO_PROXY) {
                    connection.proxy(currentProxy);
                }
                
                Document doc = connection.execute().parse();
                return doc.html();
                
            } catch (Exception e) {
                if (attempt == maxRetries) {
                    System.err.println("第 " + (attempt + 1) + " 次尝试失败: " + e.getMessage());
                }
            }
        }
        return null;
    }
    
    /**
     * 获取随机UserAgent
     */
    private static String getRandomUserAgent() {
        String[] userAgents = {
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/92.0.4515.107 Safari/537.36",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/91.0.4472.124 Safari/537.36",
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:90.0) Gecko/20100101 Firefox/90.0",
            "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/14.1.1 Safari/605.1.15"
        };
        Random random = new Random();
        return userAgents[random.nextInt(userAgents.length)];
    }
    
    /**
     * 处理获取错误
     */
    private static void handleFetchError(Exception e, JFrame parentFrame) {
        String errorMessage = e.getMessage();
        
        buildErrorMessage(errorMessage);
        
        // 方法2：直接在lambda内部构建消息
        SwingUtilities.invokeLater(() -> {
            String message = buildErrorMessage(errorMessage);
            if (currentProxy != Proxy.NO_PROXY) {
                message += "\n\n当前代理: " + proxyHost + ":" + proxyPort;
            }
            
            showErrorDialog(parentFrame, message);
        });
    }

    /**
     * 构建错误消息
     */
    private static String buildErrorMessage(String errorMessage) {
        if (errorMessage.contains("Connection reset") || errorMessage.contains("connect reset")) {
            return "连接被重置，通常是由于：\n\n" +
                   " Steam服务器限制\n" +
                   "   - Steam对自动化访问有严格限制\n" +
                   "   - 需要浏览器cookies和会话信息\n" +
                   "   - 服务器检测到非人工访问\n\n" +
                   " 网络/代理问题\n" +
                   "   - 防火墙或代理阻止连接\n" +
                   "   - 网络不稳定\n" +
                   "   - 代理服务器故障\n\n" +
                   " 解决方案\n" +
                   "   - 使用手动复制方式（推荐）\n" +
                   "   - 检查代理设置\n" +
                   "   - 更换网络环境重试";
        } else if (errorMessage.contains("timeout")) {
            return "连接超时，请检查网络连接和代理设置后重试";
        } else if (errorMessage.contains("403") || errorMessage.contains("Forbidden")) {
            return "访问被拒绝(403)，Steam服务器限制了自动化访问";
        } else {
            return "自动获取失败: " + errorMessage + "\n\n建议使用手动复制方式";
        }
    }

    /**
     * 显示错误对话框
     */
    private static void showErrorDialog(JFrame parentFrame, String message) {
        JTextArea textArea = new JTextArea(message);
        textArea.setEditable(false);
        textArea.setLineWrap(true);
        textArea.setWrapStyleWord(true);
        textArea.setBackground(parentFrame.getBackground());
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(500, 300));
        
        JOptionPane.showMessageDialog(parentFrame, scrollPane, "自动获取失败", JOptionPane.ERROR_MESSAGE);
    }
    


    /**
     * 解析并显示结果 - 确保可以传递当前列表
     */
    private static void parseAndDisplayResults(String htmlContent, JFrame parentFrame) {
        List<FriendInfo> friends = parseFriendsFromHtml(htmlContent);
        
        if (friends.isEmpty()) {
            JOptionPane.showMessageDialog(parentFrame, 
                "未找到好友数据，请确认：\n" +
                "1. SteamID是否正确\n" +
                "2. 该SteamID的好友列表是公开的\n" +
                "3. 网页内容包含好友信息", 
                "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }
        
        parentFrame.dispose();
        displayResults(friends);
    }
    
    /**
     * 验证SteamID格式
     */
    private static boolean isValidSteamId(String steamId) {
        return steamId.matches("\\d{17}");
    }
    
    /**
     * 打开网页
     */
    private static void openWebPage(String steamId) {
        try {
            String url = "https://steamcommunity.com/profiles/" + steamId + "/friends/";
            Desktop.getDesktop().browse(new URI(url));
            
            JOptionPane.showMessageDialog(null, 
                "网页已打开！\n" +
                "请按以下步骤操作：\n" +
                "1. 等待页面完全加载\n" +
                "2. 按 F12 打开开发工具\n" +
                "3. 选择 元素\n" +
                "4. 鼠标移动至<body>标签所在行，点击右键\n" +
                "5. 选择复制 > 复制OuterHTML\n" +
                "6. 关闭该提示页面返回主程序，点击\"粘贴HTML\"", 
                "操作提示", JOptionPane.INFORMATION_MESSAGE);
                
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, 
                "无法打开网页: " + e.getMessage() + 
                "\n请手动访问: https://steamcommunity.com/profiles/" + steamId + "/friends/", 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * 从剪贴板获取内容
     */
    private static String getClipboardContent() {
        try {
            return (String) Toolkit.getDefaultToolkit()
                    .getSystemClipboard()
                    .getData(java.awt.datatransfer.DataFlavor.stringFlavor);
        } catch (Exception e) {
            return null;
        }
    }
    
    /**
     * 选择并解析 HTML 文件
     */
    public static void parseHtmlFile() {
        String htmlContent = selectAndReadFile();
        if (htmlContent == null) {
            // 如果用户取消选择，返回主菜单
            createMainMenu();
            return;
        }
        
        // 解析好友数据
        List<FriendInfo> friends = parseFriendsFromHtml(htmlContent);
        
        if (friends.isEmpty()) {
            JOptionPane.showMessageDialog(null, "未找到好友数据，请检查文件格式", "提示", JOptionPane.WARNING_MESSAGE);
            createMainMenu();
            return;
        }
        
        // 显示结果
        displayResults(friends);
    }
    
    /**
     * 选择文件并读取内容 - 使用系统默认文件选择器
     */
    public static String selectAndReadFile() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("选择 Steam 好友列表 HTML 文件");
        fileChooser.setFileFilter(new FileNameExtensionFilter("HTML文件", "html", "htm", "txt"));
        
        // 设置默认路径
        if (new File(appConfig.getDefaultOpenPath()).exists()) {
            fileChooser.setCurrentDirectory(new File(appConfig.getDefaultOpenPath()));
        }
        
        // 不尝试修改文件选择器样式，使用系统默认
        int result = fileChooser.showOpenDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();
            
            // 更新默认打开路径
            appConfig.setDefaultOpenPath(selectedFile.getParent());
            saveConfig();
            
            try {
                return new String(Files.readAllBytes(Paths.get(selectedFile.getAbsolutePath())));
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "读取文件失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                return null;
            }
        }
        return null;
    }
    
    /**
     * 解析 HTML 内容并返回好友列表
     */
    public static List<FriendInfo> parseFriendsFromHtml(String htmlContent) {
        List<FriendInfo> friends = new ArrayList<>();
        
        if (htmlContent == null || htmlContent.isEmpty()) {
            return friends;
        }
        
        try {
            Document doc = Jsoup.parse(htmlContent);
            Elements friendBlocks = doc.select("div.friend_block_v2");
            
            for (Element block : friendBlocks) {
                String steamId = block.attr("data-steamid");
                String miniProfile = block.attr("data-miniprofile");
                String searchData = block.attr("data-search");
                String searchName = extractFirstName(searchData);
                
                if (!steamId.isEmpty() && !miniProfile.isEmpty()) {
                    friends.add(new FriendInfo(steamId, miniProfile, searchName));
                }
            }
            
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(null, "解析HTML失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
        
        return friends;
    }
    
    private static String extractFirstName(String searchData) {
        if (searchData == null || searchData.isEmpty()) {
            return "";
        }
        String[] parts = searchData.split(";");
        return parts.length > 0 ? parts[0].trim() : "";
    }
    
    /**
     * 导出好友列表到带日期的文件
     */
    public static boolean exportToFile(List<FriendInfo> friends) {
        if (friends.isEmpty()) {
            JOptionPane.showMessageDialog(null, "没有数据可导出", "警告", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("选择导出位置");
        
        // 生成带日期时间的默认文件名
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String defaultFileName = "steam_friends_" + timestamp + ".txt";
        fileChooser.setSelectedFile(new File(defaultFileName));
        
        int result = fileChooser.showSaveDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            File outputFile = fileChooser.getSelectedFile();
            try (PrintWriter writer = new PrintWriter(new FileWriter(outputFile))) {
                // 写入文件头
                writer.println("# Steam好友列表导出");
                writer.println("# 导出时间: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
                writer.println("# 格式: SteamID|MiniProfile|好友名称");
                writer.println("# 总数: " + friends.size());
                writer.println();
                
                // 写入数据
                for (FriendInfo friend : friends) {
                    writer.println(friend.toFileString());
                }
                
                JOptionPane.showMessageDialog(null, 
                    "导出成功！\n文件: " + outputFile.getName() + "\n好友数量: " + friends.size(), 
                    "导出完成", JOptionPane.INFORMATION_MESSAGE);
                return true;
                
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "导出失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                return false;
            }
        }
        return false;
    }
    
    /**
     * 对比两个好友列表文件 - 支持自动时间排序
     */
    public static void compareFriendFiles() {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("选择第一个好友列表文件（较早的文件）");
        fileChooser.setFileFilter(new FileNameExtensionFilter("TXT文件", "txt"));
        
        // 设置默认路径
        if (new File(appConfig.getDefaultOpenPath()).exists()) {
            fileChooser.setCurrentDirectory(new File(appConfig.getDefaultOpenPath()));
        }
        
        int result1 = fileChooser.showOpenDialog(null);
        if (result1 != JFileChooser.APPROVE_OPTION) {
            // 用户取消，返回主菜单
            createMainMenu();
            return;
        }
        
        File file1 = fileChooser.getSelectedFile();
        
        fileChooser.setDialogTitle("选择第二个好友列表文件（较新的文件）");
        int result2 = fileChooser.showOpenDialog(null);
        if (result2 != JFileChooser.APPROVE_OPTION) {
            // 用户取消，返回主菜单
            createMainMenu();
            return;
        }
        
        File file2 = fileChooser.getSelectedFile();
        
        try {
            List<FriendInfo> list1 = loadFriendsFromFile(file1);
            List<FriendInfo> list2 = loadFriendsFromFile(file2);
            
            // 自动调整文件顺序（按时间戳），确保 file1 是较早的，file2 是较新的
            FileInfo adjustedFiles = adjustFileOrderByTimestamp(file1, file2);
            
            compareAndShowResults(list1, list2, adjustedFiles.file1.getName(), adjustedFiles.file2.getName());
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, "对比失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            createMainMenu();
        }
    }

    /**
     * 与当前解析的列表进行对比 - 修改对话框提示
     */
    private static void compareWithCurrentList(List<FriendInfo> currentFriends) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("选择历史好友列表文件（与当前列表对比）");
        fileChooser.setFileFilter(new FileNameExtensionFilter("TXT文件", "txt"));
        
        // 设置默认路径
        if (new File(appConfig.getDefaultOpenPath()).exists()) {
            fileChooser.setCurrentDirectory(new File(appConfig.getDefaultOpenPath()));
        }
        
        // 添加文件选择说明
        JPanel accessory = new JPanel(new BorderLayout());
        accessory.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        accessory.setBackground(new Color(240, 240, 240));
        
        JLabel hintLabel = new JLabel("<html><body style='width: 200px'>"
                + "请选择历史好友列表文件<br>"
                + "将与当前解析的列表进行对比"
                + "</body></html>");
        hintLabel.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        accessory.add(hintLabel, BorderLayout.CENTER);
        
        fileChooser.setAccessory(accessory);
        
        int result = fileChooser.showOpenDialog(null);
        if (result != JFileChooser.APPROVE_OPTION) {
            return; // 用户取消选择
        }
        
        File selectedFile = fileChooser.getSelectedFile();
        
        try {
            List<FriendInfo> fileFriends = loadFriendsFromFile(selectedFile);
            
            // 更新默认打开路径
            appConfig.setDefaultOpenPath(selectedFile.getParent());
            saveConfig();
            
            // 当前解析列表始终作为较新的文件（file2），历史文件作为较旧的文件（file1）
            String currentListName = "当前解析列表 (" + currentFriends.size() + "个好友)";
            String historyFileName = selectedFile.getName();
            
            // 执行对比：历史文件 -> 当前列表
            compareAndShowResults(fileFriends, currentFriends, historyFileName, currentListName);
            
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null, 
                "对比失败: " + e.getMessage() + "\n请确保选择的是有效的导出文件", 
                "错误", JOptionPane.ERROR_MESSAGE);
        }
    }
    
    /**
     * 从文件名中提取时间戳
     */
    private static Date extractTimestampFromFilename(String filename) {
        try {
            // 匹配 steam_friends_yyyyMMdd_HHmmss.txt 格式
            java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("steam_friends_(\\d{8}_\\d{6})\\.txt");
            java.util.regex.Matcher matcher = pattern.matcher(filename);
            
            if (matcher.find()) {
                String timestampStr = matcher.group(1);
                SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMdd_HHmmss");
                return dateFormat.parse(timestampStr);
            }
            
            // 匹配其他可能的时间戳格式
            pattern = java.util.regex.Pattern.compile("(\\d{8}[_-]\\d{6})");
            matcher = pattern.matcher(filename);
            
            if (matcher.find()) {
                String timestampStr = matcher.group(1).replace("_", "").replace("-", "");
                if (timestampStr.length() == 14) {
                    SimpleDateFormat dateFormat = new SimpleDateFormat("yyyyMMddHHmmss");
                    return dateFormat.parse(timestampStr);
                }
            }
            
        } catch (Exception e) {
            // 时间戳解析失败，返回null
        }
        
        return null;
    }

    /**
     * 调整两个文件的顺序（按时间戳）
     */
    private static FileInfo adjustFileOrderByTimestamp(File file1, File file2) {
        Date time1 = extractTimestampFromFilename(file1.getName());
        Date time2 = extractTimestampFromFilename(file2.getName());
        
        // 如果两个文件都有有效的时间戳
        if (time1 != null && time2 != null) {
            // 如果file1的时间比file2晚，交换顺序（让时间早的在前）
            if (time1.after(time2)) {
                return new FileInfo(file2, file1, true);
            }
        }
        
        // 如果只有一个文件有时间戳，确保有时间戳的在前
        if (time1 != null && time2 == null) {
            return new FileInfo(file1, file2, false);
        }
        if (time2 != null && time1 == null) {
            return new FileInfo(file2, file1, true);
        }
        
        // 如果都没有时间戳或无法确定顺序，保持原顺序
        return new FileInfo(file1, file2, false);
    }

    /**
     * 获取时间戳的显示格式
     */
    private static String formatTimestampForDisplay(Date timestamp) {
        if (timestamp == null) return "未知时间";
        
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        return dateFormat.format(timestamp);
    }

    /**
     * 对比并显示结果 - 增强版（当前列表始终作为最新）
     */
    private static void compareAndShowResults(List<FriendInfo> list1, List<FriendInfo> list2, 
                                            String fileName1, String fileName2) {
        Set<FriendInfo> set1 = new HashSet<>(list1);
        Set<FriendInfo> set2 = new HashSet<>(list2);
        
        // 找出新增和删除的好友
        // list1 -> list2 的变化：
        // 新增好友 = 在list2中出现但在list1中没有的好友
        // 删除好友 = 在list1中出现但在list2中没有的好友
        Set<FriendInfo> added = new HashSet<>(set2);
        added.removeAll(set1);
        
        Set<FriendInfo> removed = new HashSet<>(set1);
        removed.removeAll(set2);
        
        // 找出改名的好友（SteamID相同但名称不同）
        List<NameChangeInfo> nameChanges = findNameChanges(list1, list2);
        
        // 提取时间信息用于显示
        Date time1 = extractTimestampFromFilename(fileName1);
        Date time2 = extractTimestampFromFilename(fileName2);
        
        // 判断是否为当前列表对比
        boolean isCurrentListComparison = fileName2.contains("当前解析列表");
        
        // 创建对比结果窗口
        JFrame compareFrame = new JFrame("好友列表对比结果");
        compareFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        compareFrame.setSize(1000, 700);
        compareFrame.setLocationRelativeTo(null);
        
        // 设置背景色
        compareFrame.getContentPane().setBackground(Color.BLACK);
        
        JTextArea textArea = new JTextArea();
        textArea.setEditable(false);
        textArea.setFont(new Font("微软雅黑", Font.PLAIN, 12));
        textArea.setBackground(Color.BLACK);
        textArea.setForeground(Color.WHITE);
        textArea.setCaretColor(Color.WHITE);
        
        StringBuilder result = new StringBuilder();
        result.append("=== Steam好友列表对比结果 ===\n\n");
        
        // 显示文件信息和时间戳
        result.append("[文件信息]:\n");
        
        if (isCurrentListComparison) {
            // 当前列表对比的特殊显示
            result.append("  [旧] ").append(fileName1);
            if (time1 != null) {
                result.append(" [").append(formatTimestampForDisplay(time1)).append("]");
            }
            result.append(" (好友数: ").append(list1.size()).append(")\n");
            
            result.append("  [+] ").append(fileName2);
            result.append(" (好友数: ").append(list2.size()).append(")\n");
            
            result.append("   对比方向: 历史文件 → 当前列表\n");
        } else {
            // 普通文件对比
            result.append("  [旧] ").append(fileName1);
            if (time1 != null) {
                result.append(" [").append(formatTimestampForDisplay(time1)).append("]");
            }
            result.append(" (好友数: ").append(list1.size()).append(")\n");
            
            result.append("  [+] ").append(fileName2);
            if (time2 != null) {
                result.append(" [").append(formatTimestampForDisplay(time2)).append("]");
            }
            result.append(" (好友数: ").append(list2.size()).append(")\n");
            
            // 显示时间顺序提示
            if (time1 != null && time2 != null) {
                if (time1.before(time2)) {
                    result.append("   时间顺序: ").append(fileName1).append(" → ").append(fileName2).append("\n");
                } else if (time1.after(time2)) {
                    result.append("   时间顺序: ").append(fileName2).append(" → ").append(fileName1).append(" (已自动调整)\n");
                } else {
                    result.append("   时间顺序: 相同时间\n");
                }
            } else if (time1 != null) {
                result.append("   时间信息: 仅历史文件有时间戳\n");
            } else if (time2 != null) {
                result.append("   时间信息: 仅较新文件有时间戳\n");
            } else {
                result.append("   时间信息: 按选择顺序对比 (文件1 → 文件2)\n");
            }
        }
        result.append("\n");
        
        // 统计信息
        result.append("[统计信息]:\n");
        result.append("   新增好友: ").append(added.size()).append(" 个\n");
        result.append("   删除好友: ").append(removed.size()).append(" 个\n");
        result.append("   改名好友: ").append(nameChanges.size()).append(" 个\n");
        result.append("   总计变化: +").append(added.size())
              .append(" -").append(removed.size())
              .append(" [>]").append(nameChanges.size()).append("\n\n");
        
        if (added.isEmpty() && removed.isEmpty() && nameChanges.isEmpty()) {
            result.append(">> 好友列表没有任何变化\n");
        } else {
            // 显示新增好友（在较新文件中新增的好友）
            if (!added.isEmpty()) {
                result.append("[+] 新增好友 (").append(added.size()).append(" 个):\n");
                if (isCurrentListComparison) {
                    result.append("   (在当前列表中新增的好友)\n");
                } else {
                    result.append("   (在 ").append(fileName2).append(" 中新增的好友)\n");
                }
                int count = 1;
                for (FriendInfo friend : added) {
                    result.append("   ").append(count).append(". ")
                          .append(friend.getSearchName())
                          .append(" (SteamID: ").append(friend.getSteamId()).append(")\n");
                    count++;
                }
                result.append("\n");
            }
            
            // 显示删除好友（在较新文件中删除的好友）
            if (!removed.isEmpty()) {
                result.append("[-] 删除好友 (").append(removed.size()).append(" 个):\n");
                if (isCurrentListComparison) {
                    result.append("   (在当前列表中删除的好友)\n");
                } else {
                    result.append("   (在 ").append(fileName2).append(" 中删除的好友)\n");
                }
                int count = 1;
                for (FriendInfo friend : removed) {
                    result.append("   ").append(count).append(". ")
                          .append(friend.getSearchName())
                          .append(" (SteamID: ").append(friend.getSteamId()).append(")\n");
                    count++;
                }
                result.append("\n");
            }
            
            // 显示改名好友
            if (!nameChanges.isEmpty()) {
                result.append("[>] 改名好友 (").append(nameChanges.size()).append(" 个):\n");
                if (isCurrentListComparison) {
                    result.append("   (历史文件 → 当前列表)\n");
                } else {
                    result.append("   (").append(fileName1).append(" → ").append(fileName2).append(")\n");
                }
                int count = 1;
                for (NameChangeInfo nameChange : nameChanges) {
                    result.append("   ").append(count).append(". ")
                          .append(nameChange.getOldName())
                          .append(" → ").append(nameChange.getNewName())
                          .append(" (SteamID: ").append(nameChange.getSteamId()).append(")\n");
                    count++;
                }
                result.append("\n");
            }
        }
        
        // 详细变化统计
        result.append("[详细变化]:\n");
        result.append("   +").append(added.size()).append(" 新增 | -").append(removed.size())
              .append(" 删除 | [>]").append(nameChanges.size()).append(" 改名\n");
        
        // 添加对比说明
        result.append("\n[对比说明]:\n");
        if (isCurrentListComparison) {
            result.append("   • 新增好友: 在当前解析列表中新增的好友\n");
            result.append("   • 删除好友: 从历史好友列表中删除的好友\n");
            result.append("   • 改名好友: 好友名称从历史文件到当前列表的变化\n");
        } else {
            result.append("   • 新增好友: 在 ").append(fileName2).append(" 中新增的好友\n");
            result.append("   • 删除好友: 在 ").append(fileName2).append(" 中删除的好友\n");
            result.append("   • 改名好友: 好友名称从 ").append(fileName1).append(" 到 ").append(fileName2).append(" 的变化\n");
        }
        
        textArea.setText(result.toString());
        
        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.getViewport().setBackground(Color.BLACK);
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        // 添加按钮面板
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.BLACK);
        
        JButton saveButton = new JButton("保存对比结果");
        saveButton.setBackground(new Color(50, 50, 50));
        saveButton.setForeground(Color.WHITE);
        saveButton.setFocusPainted(false);
        saveButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton exportDetailsButton = new JButton("导出详细报告");
        exportDetailsButton.setBackground(new Color(50, 50, 50));
        exportDetailsButton.setForeground(Color.WHITE);
        exportDetailsButton.setFocusPainted(false);
        exportDetailsButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton recompareButton = new JButton("🔄 重新对比");
        recompareButton.setBackground(new Color(50, 50, 50));
        recompareButton.setForeground(Color.WHITE);
        recompareButton.setFocusPainted(false);
        recompareButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton backButton = new JButton("返回主菜单");
        backButton.setBackground(new Color(50, 50, 50));
        backButton.setForeground(Color.WHITE);
        backButton.setFocusPainted(false);
        backButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        // 按钮事件
        saveButton.addActionListener(_ -> saveComparisonResult(result.toString()));
        exportDetailsButton.addActionListener(_ -> exportDetailedReport(list1, list2, fileName1, fileName2, added, removed, nameChanges));
        recompareButton.addActionListener(_ -> {
            compareFrame.dispose();
            if (isCurrentListComparison) {
                // 如果是当前列表对比，需要重新解析或返回主菜单
                createMainMenu();
            } else {
                compareFriendFiles();
            }
        });
        backButton.addActionListener(_ -> {
            compareFrame.dispose();
            createMainMenu();
        });
        
        buttonPanel.add(saveButton);
        buttonPanel.add(exportDetailsButton);
        buttonPanel.add(recompareButton);
        buttonPanel.add(backButton);
        
        compareFrame.setLayout(new BorderLayout());
        compareFrame.add(scrollPane, BorderLayout.CENTER);
        compareFrame.add(buttonPanel, BorderLayout.SOUTH);
        
        compareFrame.setVisible(true);
    }

    /**
     * 找出改名的好友（SteamID相同但名称不同）
     */
    private static List<NameChangeInfo> findNameChanges(List<FriendInfo> list1, List<FriendInfo> list2) {
        List<NameChangeInfo> nameChanges = new ArrayList<>();
        
        // 创建SteamID到FriendInfo的映射
        Map<String, FriendInfo> map1 = new HashMap<>();
        Map<String, FriendInfo> map2 = new HashMap<>();
        
        for (FriendInfo friend : list1) {
            map1.put(friend.getSteamId(), friend);
        }
        
        for (FriendInfo friend : list2) {
            map2.put(friend.getSteamId(), friend);
        }
        
        // 找出在两个列表中都有但名称不同的好友
        for (String steamId : map1.keySet()) {
            if (map2.containsKey(steamId)) {
                FriendInfo friend1 = map1.get(steamId);
                FriendInfo friend2 = map2.get(steamId);
                
                // 如果SteamID相同但名称不同，说明改名了
                if (!friend1.getSearchName().equals(friend2.getSearchName())) {
                    nameChanges.add(new NameChangeInfo(steamId, friend1.getSearchName(), friend2.getSearchName()));
                }
            }
        }
        
        return nameChanges;
    }

    /**
     * 导出详细对比报告
     */
    private static void exportDetailedReport(List<FriendInfo> list1, List<FriendInfo> list2,
                                           String fileName1, String fileName2,
                                           Set<FriendInfo> added, Set<FriendInfo> removed,
                                           List<NameChangeInfo> nameChanges) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("保存详细对比报告");
        
        // 设置默认路径
        if (new File(appConfig.getDefaultSavePath()).exists()) {
            fileChooser.setCurrentDirectory(new File(appConfig.getDefaultSavePath()));
        }
        
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String defaultFileName = "friend_comparison_detailed_" + timestamp + ".txt";
        fileChooser.setSelectedFile(new File(defaultFileName));
        
        int result = fileChooser.showSaveDialog(null);
        if (result == JFileChooser.APPROVE_OPTION) {
            File outputFile = fileChooser.getSelectedFile();
            
            // 更新默认保存路径
            appConfig.setDefaultSavePath(outputFile.getParent());
            saveConfig();
            
            try (PrintWriter writer = new PrintWriter(new FileWriter(outputFile))) {
                writer.println("=== Steam好友列表详细对比报告 ===");
                writer.println("生成时间: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
                writer.println();
                writer.println("对比文件:");
                writer.println("  文件1: " + fileName1 + " (好友数: " + list1.size() + ")");
                writer.println("  文件2: " + fileName2 + " (好友数: " + list2.size() + ")");
                writer.println();
                
                writer.println("统计摘要:");
                writer.println("  新增好友: " + added.size() + " 个");
                writer.println("  删除好友: " + removed.size() + " 个");
                writer.println("  改名好友: " + nameChanges.size() + " 个");
                writer.println("  总计变化: +" + added.size() + " -" + removed.size() + " [>]" + nameChanges.size());
                writer.println();
                
                // 新增好友详情
                if (!added.isEmpty()) {
                    writer.println("新增好友详情 (" + added.size() + " 个):");
                    writer.println("=" .repeat(50));
                    int count = 1;
                    for (FriendInfo friend : added) {
                        writer.printf("%3d. %-30s (SteamID: %s)%n", 
                                     count, friend.getSearchName(), friend.getSteamId());
                        count++;
                    }
                    writer.println();
                }
                
                // 删除好友详情
                if (!removed.isEmpty()) {
                    writer.println("删除好友详情 (" + removed.size() + " 个):");
                    writer.println("=" .repeat(50));
                    int count = 1;
                    for (FriendInfo friend : removed) {
                        writer.printf("%3d. %-30s (SteamID: %s)%n", 
                                     count, friend.getSearchName(), friend.getSteamId());
                        count++;
                    }
                    writer.println();
                }
                
                // 改名好友详情
                if (!nameChanges.isEmpty()) {
                    writer.println("改名好友详情 (" + nameChanges.size() + " 个):");
                    writer.println("=" .repeat(80));
                    writer.println("   旧名称 → 新名称");
                    writer.println("-".repeat(80));
                    int count = 1;
                    for (NameChangeInfo nameChange : nameChanges) {
                        writer.printf("%3d. %-25s → %-25s (SteamID: %s)%n", 
                                     count, 
                                     nameChange.getOldName(),
                                     nameChange.getNewName(),
                                     nameChange.getSteamId());
                        count++;
                    }
                    writer.println();
                }
                
                // 完整的好友列表（可选）
                writer.println("完整好友列表对比:");
                writer.println("=" .repeat(100));
                writer.printf("%-40s %-40s %-15s%n", "文件1名称", "文件2名称", "SteamID");
                writer.println("-".repeat(100));
                
                // 合并所有好友的SteamID
                Set<String> allSteamIds = new TreeSet<>();
                for (FriendInfo friend : list1) allSteamIds.add(friend.getSteamId());
                for (FriendInfo friend : list2) allSteamIds.add(friend.getSteamId());
                
                // 创建映射以便快速查找
                Map<String, String> nameMap1 = new HashMap<>();
                Map<String, String> nameMap2 = new HashMap<>();
                for (FriendInfo friend : list1) nameMap1.put(friend.getSteamId(), friend.getSearchName());
                for (FriendInfo friend : list2) nameMap2.put(friend.getSteamId(), friend.getSearchName());
                
                for (String steamId : allSteamIds) {
                    String name1 = nameMap1.getOrDefault(steamId, "[已删除]");
                    String name2 = nameMap2.getOrDefault(steamId, "[已删除]");
                    
                    String status = "相同";
                    if (name1.equals("[已删除]")) status = "新增";
                    else if (name2.equals("[已删除]")) status = "删除";
                    else if (!name1.equals(name2)) status = "改名";
                    
                    writer.printf("%-40s %-40s %-15s [%s]%n", 
                                 name1.length() > 38 ? name1.substring(0, 35) + "..." : name1,
                                 name2.length() > 38 ? name2.substring(0, 35) + "..." : name2,
                                 steamId, status);
                }
                
                JOptionPane.showMessageDialog(null, 
                    "详细报告已保存！\n文件: " + outputFile.getName(), 
                    "导出成功", JOptionPane.INFORMATION_MESSAGE);
                    
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, 
                    "导出详细报告失败: " + e.getMessage(), 
                    "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    /**
     * 从文件加载好友列表
     */
    private static List<FriendInfo> loadFriendsFromFile(File file) throws IOException {
        List<FriendInfo> friends = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                // 跳过注释行和空行
                if (line.trim().isEmpty() || line.startsWith("#")) continue;
                
                FriendInfo friend = FriendInfo.fromFileString(line);
                if (friend != null) {
                    friends.add(friend);
                }
            }
        }
        return friends;
    }
    
    
    
    /**
     * 保存对比结果到文件
     */
    private static void saveComparisonResult(String result) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("保存对比结果");
        
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String defaultFileName = "friend_comparison_" + timestamp + ".txt";
        fileChooser.setSelectedFile(new File(defaultFileName));
        
        int resultCode = fileChooser.showSaveDialog(null);
        if (resultCode == JFileChooser.APPROVE_OPTION) {
            File outputFile = fileChooser.getSelectedFile();
            try (PrintWriter writer = new PrintWriter(new FileWriter(outputFile))) {
                writer.write(result);
                JOptionPane.showMessageDialog(null, "对比结果已保存", "成功", JOptionPane.INFORMATION_MESSAGE);
            } catch (Exception e) {
                JOptionPane.showMessageDialog(null, "保存失败: " + e.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
    
    /**
     * 显示结果在图形界面中 - 黑色主题
     */
    public static void displayResults(List<FriendInfo> friends) {
        if (friends.isEmpty()) {
            JOptionPane.showMessageDialog(null, "未找到好友数据", "结果", JOptionPane.INFORMATION_MESSAGE);
            createMainMenu();
            return;
        }
        
        // 创建结果显示窗口
        JFrame resultFrame = new JFrame("Steam 好友解析结果 - 共 " + friends.size() + " 个好友");
        resultFrame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        resultFrame.setSize(800, 600);
        resultFrame.setLocationRelativeTo(null);
        
        // 设置背景色
        resultFrame.getContentPane().setBackground(Color.BLACK);
        
        // 创建表格数据
        String[] columnNames = {"序号", "SteamID", "MiniProfile", "好友名称"};
        Object[][] data = new Object[friends.size()][4];
        
        for (int i = 0; i < friends.size(); i++) {
            FriendInfo friend = friends.get(i);
            data[i][0] = i + 1;
            data[i][1] = friend.getSteamId();
            data[i][2] = friend.getMiniProfile();
            data[i][3] = friend.getSearchName();
        }
        
        // 创建表格
        JTable table = new JTable(data, columnNames);
        
        // 设置表格深色主题
        table.setBackground(new Color(30, 30, 30));
        table.setForeground(Color.WHITE);
        table.setGridColor(new Color(80, 80, 80));
        table.setSelectionBackground(new Color(70, 130, 180));
        table.setSelectionForeground(Color.WHITE);
        table.setFont(new Font("微软雅黑", Font.PLAIN, 11));
        table.setRowHeight(25);
        
        // 设置表头深色主题
        table.getTableHeader().setBackground(new Color(50, 50, 50));
        table.getTableHeader().setForeground(Color.WHITE);
        table.getTableHeader().setFont(new Font("微软雅黑", Font.BOLD, 12));
        
        JScrollPane scrollPane = new JScrollPane(table);
        scrollPane.getViewport().setBackground(new Color(30, 30, 30));
        scrollPane.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        // 添加按钮面板
        JButton exportButton = new JButton("导出到文件");
        exportButton.setBackground(new Color(50, 50, 50));
        exportButton.setForeground(Color.WHITE);
        exportButton.setFocusPainted(false);
        exportButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton compareButton = new JButton("对比好友列表");
        compareButton.setBackground(new Color(50, 50, 50));
        compareButton.setForeground(Color.WHITE);
        compareButton.setFocusPainted(false);
        compareButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton compareWithCurrentButton = new JButton("🔄 与当前列表对比");
        compareWithCurrentButton.setBackground(new Color(255, 215, 0));
        compareWithCurrentButton.setForeground(Color.BLACK);
        compareWithCurrentButton.setFocusPainted(false);
        compareWithCurrentButton.setBorder(BorderFactory.createLineBorder(new Color(255, 200, 0)));
        
        JButton consoleButton = new JButton("控制台输出");
        consoleButton.setBackground(new Color(50, 50, 50));
        consoleButton.setForeground(Color.WHITE);
        consoleButton.setFocusPainted(false);
        consoleButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        JButton backButton = new JButton("返回主菜单");
        backButton.setBackground(new Color(50, 50, 50));
        backButton.setForeground(Color.WHITE);
        backButton.setFocusPainted(false);
        backButton.setBorder(BorderFactory.createLineBorder(new Color(80, 80, 80)));
        
        // 按钮事件
        exportButton.addActionListener(_ -> exportToFile(friends));
        
        compareButton.addActionListener(_ -> {
            resultFrame.dispose();
            compareFriendFiles();
        });
        
        compareWithCurrentButton.addActionListener(_ -> {
            compareWithCurrentList(friends);
        });
        
        consoleButton.addActionListener(_ -> exportToConsole(friends));
        
        backButton.addActionListener(_ -> {
            resultFrame.dispose();
            createMainMenu();
        });
        
        JPanel buttonPanel = new JPanel();
        buttonPanel.setBackground(Color.BLACK);
        buttonPanel.add(exportButton);
        buttonPanel.add(compareButton);
        buttonPanel.add(compareWithCurrentButton);
        buttonPanel.add(consoleButton);
        buttonPanel.add(backButton);
        
        // 布局
        resultFrame.setLayout(new BorderLayout());
        resultFrame.add(scrollPane, BorderLayout.CENTER);
        resultFrame.add(buttonPanel, BorderLayout.SOUTH);
        
        resultFrame.setVisible(true);
    }
    
    /**
     * 导出结果到控制台
     */
    private static void exportToConsole(List<FriendInfo> friends) {
        System.out.println("=== Steam 好友列表解析结果 ===");
        System.out.println("共找到 " + friends.size() + " 个好友");
        System.out.println("导出时间: " + new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
        System.out.println("=============================");
        
        for (int i = 0; i < friends.size(); i++) {
            FriendInfo friend = friends.get(i);
            System.out.printf("%3d. SteamID: %s, MiniProfile: %s, Name: %s%n", 
                            i + 1, friend.getSteamId(), friend.getMiniProfile(), friend.getSearchName());
        }
        
        System.out.println("=============================");
        JOptionPane.showMessageDialog(null, "结果已导出到控制台", "导出完成", JOptionPane.INFORMATION_MESSAGE);
    }
    /**
     * 主方法
     */
    public static void main(String[] args) {
    	System.out.println(CONFIG_FILE_PATH);
        // 设置界面风格
        try {
        	// 在主方法中添加
            UIManager.setLookAndFeel(UIManager.getLookAndFeel());
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // 加载配置文件
        loadConfig();
        
        // 创建主菜单
        createMainMenu();
    }
}