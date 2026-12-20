package com.practice.sk.poi;

import com.alibaba.excel.EasyExcel;
import com.github.pjfanning.xlsx.StreamingReader;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExcelMigrationTest {
    @Test
    void readsTextAndNumbersFromAnEasyExcelWorkbook() throws Exception {
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        EasyExcel.write(output).sheet("数据").doWrite(List.of(List.of("样例", 42)));
        try (Workbook book = StreamingReader.builder().rowCacheSize(10)
                .open(new ByteArrayInputStream(output.toByteArray()))) {
            Row row = book.getSheetAt(0).iterator().next();
            assertEquals("样例", ExcelRead.getCellStringVal(row.getCell(0)));
            assertEquals("42.0", ReadBigFile.getCellStringVal(row.getCell(1)));
            assertEquals("", ReadBigFile.getCellStringVal(row.getCell(2)));
        }
    }
}
