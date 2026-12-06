package com.hospital.util;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Ported as-is from the old AppointmentHandler's generateSlots/isLunchBreak logic. */
public class SlotUtil {

    public static List<String> generateSlots(String startTime, String endTime, int durationMin) {
        List<String> slots = new ArrayList<>();
        String[] s = startTime.split(":");
        String[] e = endTime.split(":");
        int h = Integer.parseInt(s[0]), m = Integer.parseInt(s[1]);
        int endH = Integer.parseInt(e[0]), endM = Integer.parseInt(e[1]);

        while (h < endH || (h == endH && m < endM)) {
            slots.add(String.format("%02d:%02d:00", h, m));
            m += durationMin;
            while (m >= 60) { m -= 60; h++; }
        }
        return slots;
    }

    public static boolean isLunchBreak(String slot, String lunchStart, String lunchEnd) {
        try {
            LocalTime time = LocalTime.parse(slot);
            return !time.isBefore(LocalTime.parse(lunchStart)) && !time.isAfter(LocalTime.parse(lunchEnd));
        } catch (RuntimeException e) {
            return false;
        }
    }
}
