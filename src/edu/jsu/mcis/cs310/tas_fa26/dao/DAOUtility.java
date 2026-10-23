
package edu.jsu.mcis.cs310.tas_fa26.dao;

import edu.jsu.mcis.cs310.tas_fa26.Punch;
import java.time.*;
import java.util.*;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeFormatter;
import com.github.cliftonlabs.json_simple.*;
import static edu.jsu.mcis.cs310.tas_fa26.EventType.CLOCK_IN;
import static edu.jsu.mcis.cs310.tas_fa26.EventType.CLOCK_OUT;
import static edu.jsu.mcis.cs310.tas_fa26.EventType.TIME_OUT;
import edu.jsu.mcis.cs310.tas_fa26.PunchAdjustmentType;
import edu.jsu.mcis.cs310.tas_fa26.Shift;


/**
 * 
 * Utility class for DAOs.  This is a final, non-constructable class containing
 * common DAO logic and other repeated and/or standardized code, refactored into
 * individual static methods.
 * 
 */
public final class DAOUtility {

    private DAOUtility() {
        // Prevent instantiation
    }

    public static String getPunchListAsJSON(ArrayList<Punch> punchList) {

        JsonArray jsonArray = new JsonArray();

        DateTimeFormatter formatter =
                DateTimeFormatter.ofPattern(
                        "EEE MM/dd/yyyy HH:mm:ss",
                        Locale.US
                );

        for (Punch punch : punchList) {

            JsonObject jsonPunch = new JsonObject();

            jsonPunch.put("id",
                    String.valueOf(punch.getID()));

            jsonPunch.put("terminalid",
                    String.valueOf(punch.getTerminalid()));

            jsonPunch.put("badgeid",
                    punch.getBadge().getId());

            jsonPunch.put("originaltimestamp",
                    punch.getOriginaltimestamp()
                            .format(formatter)
                            .toUpperCase(Locale.US));

            jsonPunch.put("adjustedtimestamp",
                    punch.getAdjustedtimestamp() == null
                            ? ""
                            : punch.getAdjustedtimestamp()
                                    .format(formatter)
                                    .toUpperCase(Locale.US));

            jsonPunch.put("adjustmenttype",
                    punch.getAdjustmenttype() == null
                            ? "None"
                            : punch.getAdjustmenttype().toString());

            jsonPunch.put("punchtype",
                    punch.getPunchtype().toString());

            jsonArray.add(jsonPunch);
        }

        return Jsoner.serialize(jsonArray);
    }

public static String getPunchListPlusTotalsAsJSON(ArrayList<Punch> punchlist, Shift shift) {

    ArrayList<HashMap<String, String>> jsonData = new ArrayList<>();


    for (Punch p : punchlist) {

        HashMap<String, String> punchData = new HashMap<>();

        punchData.put("id", String.valueOf(p.getID()));
        punchData.put("badgeid", String.valueOf(p.getBadge().getId()));
        punchData.put("terminalid", String.valueOf(p.getTerminalid()));
        punchData.put("punchtype", String.valueOf(p.getPunchtype()));
        punchData.put("adjustmenttype", String.valueOf(p.getAdjustmenttype()));
        punchData.put("originaltimestamp", String.valueOf(p.printOriginal()));
        punchData.put("adjustedtimestamp", String.valueOf(p.printAdjusted()));

        jsonData.add(punchData);
    }


    int totalMinutes = calculateTotalMinutes(punchlist, shift);
    double absenteeism = calculateAbsenteeism(punchlist, shift);


    HashMap<String, Object> json = new HashMap<>();

    json.put("absenteeism", String.format("%.2f%%", absenteeism));
    json.put("totalminutes", String.valueOf(totalMinutes));
    json.put("punchlist", jsonData);

    return Jsoner.serialize(json);
}

public static int calculateTotalMinutes(ArrayList<Punch> dailypunchlist, Shift shift) {

    int totalMinutes = 0;
    LocalDateTime clockInTime = null;

    boolean hasLunchStart = false;
    boolean hasLunchStop = false;

    for (Punch punch : dailypunchlist) {

        LocalDateTime timestamp = punch.getAdjustedtimestamp();

        if (timestamp == null) {
            timestamp = punch.getOriginaltimestamp();
        }

        switch (punch.getPunchtype()) {

            case CLOCK_IN:
                clockInTime = timestamp;

                if (punch.getAdjustmenttype() == PunchAdjustmentType.LUNCH_STOP) {
                    hasLunchStop = true;
                }

                break;

            case CLOCK_OUT:
                if (clockInTime != null) {
                    totalMinutes += (int) Duration.between(
                            clockInTime, timestamp
                    ).toMinutes();

                    clockInTime = null;
                }

                if (punch.getAdjustmenttype() == PunchAdjustmentType.LUNCH_START) {
                    hasLunchStart = true;
                }

                break;

            case TIME_OUT:
                // Do not count time-out intervals as worked time.
                
                clockInTime = null;
                break;
        }
    }
    if (totalMinutes > shift.getLunchthreshold()
            && !(hasLunchStart && hasLunchStop)) {

        totalMinutes -= shift.getLunchduration();
    }

    return Math.max(totalMinutes, 0);
    }
}

//code above by Brayden H. and Jeremiah Brand