package vn.datvexe.trip.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

/**
 * Cot TIME (gio chay cua ke hoach) luu dang chuoi "HH:mm:ss", khong qua java.sql.Time.
 * java.sql.Time gan ngay 1970-01-01 va quy doi theo mui gio JVM; Asia/Ho_Chi_Minh nam 1970 la UTC+8
 * nen 06:00 bi doc thanh 14:00. MySQL tu chuyen chuoi <-> TIME.
 */
@Converter
public class LocalTimeConverter implements AttributeConverter<LocalTime, String> {
    private static final DateTimeFormatter HMS = DateTimeFormatter.ofPattern("HH:mm:ss");
    @Override public String convertToDatabaseColumn(LocalTime t) { return t == null ? null : t.format(HMS); }
    @Override public LocalTime convertToEntityAttribute(String s) { return s == null ? null : LocalTime.parse(s.length() == 5 ? s + ":00" : s); }
}
