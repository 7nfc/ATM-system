package com.atm.server.util;

import com.atm.server.model.Account;
import org.apache.poi.ss.usermodel.*;// 用于处理Excel文件
import org.apache.poi.xssf.usermodel.XSSFWorkbook;// 用于处理XLSX文件

import java.io.*;
import java.util.*;

/**
 * Excel工具类，提供了导入和导出账户数据的功能。
 */
public class ExcelUtil {

    /**
     * 将账户数据导出到Excel文件。
     *
     * @param accounts 要导出的账户列表
     * @param filePath 导出文件的路径
     * @throws IOException 如果导出过程中发生IO错误
     */
    public static void exportAccountsToExcel(List<Account> accounts, String filePath) throws IOException {
        try (Workbook workbook = new XSSFWorkbook()) {// 创建新的工作簿
            Sheet sheet = workbook.createSheet("账户数据");

            // 创建表头
            Row headerRow = sheet.createRow(0);
            String[] headers = {"用户名", "账号", "密码", "余额", "状态"};
            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
            }

            // 填充数据
            int rowNum = 1;
            for (Account account : accounts) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(account.getUsername());
                row.createCell(1).setCellValue(account.getAccountNumber());
                row.createCell(2).setCellValue(account.getPassword());
                row.createCell(3).setCellValue(account.getBalance());
                row.createCell(4).setCellValue(account.getStatus());
            }

            // 自动调整列宽
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // 写入文件
            try (FileOutputStream outputStream = new FileOutputStream(filePath)) {
                workbook.write(outputStream);
            }
        }
    }

    /**
     * 从Excel文件导入账户数据。
     *
     * @param filePath 导入文件的路径
     * @return 导入的账户列表
     * @throws IOException 如果导入过程中发生IO错误
     */
    public static List<Account> importAccountsFromExcel(String filePath) throws IOException {
        List<Account> accounts = new ArrayList<>();

        try (Workbook workbook = WorkbookFactory.create(new File(filePath))) {
            Sheet sheet = workbook.getSheetAt(0);
            Iterator<Row> rowIterator = sheet.iterator();

            // 跳过表头
            if (rowIterator.hasNext()) rowIterator.next();

            while (rowIterator.hasNext()) {
                Row row = rowIterator.next();
                Account account = new Account(
                        getCellStringValue(row.getCell(0)), // 用户名
                        getCellStringValue(row.getCell(1)), // 账号
                        getCellStringValue(row.getCell(2)), // 密码
                        getCellNumericValue(row.getCell(3)), // 余额
                        getCellStringValue(row.getCell(4))  // 状态
                );
                accounts.add(account);
            }
        }
        return accounts;
    }
    /**
     * 获取单元格的字符串值。
     *
     * @param cell 要获取值的单元格
     * @return 单元格的值，如果单元格为空则返回空字符串
     */
    private static String getCellStringValue(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();// 处理字符串类型
            case NUMERIC:
                return String.valueOf((int) cell.getNumericCellValue());// 处理数字类型
            default:
                return "";
        }
    }
    /**
     * 获取单元格的数值值。
     *
     * @param cell 要获取值的单元格
     * @return 单元格的值，如果单元格为空则返回0
     */
    private static double getCellNumericValue(Cell cell) {
        return cell == null ? 0 : cell.getNumericCellValue();
    }
}