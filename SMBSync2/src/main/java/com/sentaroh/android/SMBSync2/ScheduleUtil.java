package com.sentaroh.android.SMBSync2;

/*
The MIT License (MIT)
Copyright (c) 2011 Sentaroh

Permission is hereby granted, free of charge, to any person obtaining a copy of
this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights to use,
copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software,
and to permit persons to whom the Software is furnished to do so, subject to
the following conditions:

The above copyright notice and this permission notice shall be included in all copies or
substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR IMPLIED,
INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY, FITNESS FOR A PARTICULAR
PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION OF CONTRACT,
TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR
OTHER DEALINGS IN THE SOFTWARE.

*/

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.preference.PreferenceManager;
import android.widget.TextView;

import com.sentaroh.android.Utilities.StringUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Map;
import java.util.TimeZone;

import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_NAME_MAX_LENGTH;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_LIST_SEPARATOR;
import static com.sentaroh.android.SMBSync2.Constants.SYNC_TASK_NAME_UNUSABLE_CHARACTER;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_LAST_SCHEDULED_UTC_TIME_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_DAY_OF_THE_WEEK_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_ENABLED_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_HOURS_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_INTERVAL_FIRST_RUN_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_LAST_EXEC_TIME_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_MINUTES_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_SAVED_DATA_V2;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_SAVED_DATA_V3;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_SAVED_DATA_V4;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_SAVED_DATA_V5;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SCHEDULE_TYPE_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SEPARATOR_DUMMY_DATA;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SEPARATOR_ENTRY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SEPARATOR_ITEM;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SYNC_DELAYED_TIME_FOR_WIFI_ON_DEFAULT_VALUE;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SYNC_DELAYED_TIME_FOR_WIFI_ON_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SYNC_PROFILE_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SYNC_WIFI_OFF_AFTER_SYNC_END_KEY;
import static com.sentaroh.android.SMBSync2.ScheduleConstants.SCHEDULER_SYNC_WIFI_ON_BEFORE_SYNC_START_KEY;

public class ScheduleUtil {

    final static public ArrayList<ScheduleItem> loadScheduleData(Context c, GlobalParameters gp) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        ArrayList<ScheduleItem> sl = new ArrayList<ScheduleItem>();
        ScheduleItem sp = new ScheduleItem();
        String v2_data = prefs.getString(SCHEDULER_SCHEDULE_SAVED_DATA_V2, "-1");
        String v3_data = prefs.getString(SCHEDULER_SCHEDULE_SAVED_DATA_V3, "-1");
        String v4_data = prefs.getString(SCHEDULER_SCHEDULE_SAVED_DATA_V4, "-1");
        String v5_data = prefs.getString(SCHEDULER_SCHEDULE_SAVED_DATA_V5, "-1");
        if (!v5_data.equals("-1")) {
            sl = buildScheduleListV5(gp, v5_data);
        } else if (!v4_data.equals("-1")) {
            sl = buildScheduleListV4(gp, v4_data);
            saveScheduleData(c, gp, sl);
        } else if (!v3_data.equals("-1")) {
            sl = buildScheduleListV3(gp, v3_data);
            saveScheduleData(c, gp, sl);
        } else if (!v2_data.equals("-1")) {
            sl = buildScheduleListV2(gp, v2_data);
            saveScheduleData(c, gp, sl);
        } else {
            if (!prefs.getString(SCHEDULER_SCHEDULE_HOURS_KEY, "-1").equals("-1")) {
                sp.scheduleName = "NO NAME";
                sp.scheduleEnabled = prefs.getBoolean(SCHEDULER_SCHEDULE_ENABLED_KEY, false);
//                sp.scheduleIntervalFirstRunImmed = prefs.getBoolean(SCHEDULER_SCHEDULE_INTERVAL_FIRST_RUN_KEY, false);
                sp.scheduleType = prefs.getString(SCHEDULER_SCHEDULE_TYPE_KEY, ScheduleItem.SCHEDULER_SCHEDULE_TYPE_EVERY_DAY);
                sp.scheduleHours = prefs.getString(SCHEDULER_SCHEDULE_HOURS_KEY, "00");
                sp.scheduleMinutes = prefs.getString(SCHEDULER_SCHEDULE_MINUTES_KEY, "00");
                sp.scheduleDayOfTheWeek = prefs.getString(SCHEDULER_SCHEDULE_DAY_OF_THE_WEEK_KEY, "0000000");

                sp.scheduleLastExecTime = prefs.getLong(SCHEDULER_SCHEDULE_LAST_EXEC_TIME_KEY, -1);
                if (sp.scheduleLastExecTime == 0)
                    sp.scheduleLastExecTime = System.currentTimeMillis();

                sp.syncTaskList = prefs.getString(SCHEDULER_SYNC_PROFILE_KEY, "");

                sp.syncWifiOnBeforeStart = prefs.getBoolean(SCHEDULER_SYNC_WIFI_ON_BEFORE_SYNC_START_KEY, false);
                sp.syncWifiOffAfterEnd = prefs.getBoolean(SCHEDULER_SYNC_WIFI_OFF_AFTER_SYNC_END_KEY, false);

                sp.syncDelayAfterWifiOn = Integer.parseInt(
                        prefs.getString(SCHEDULER_SYNC_DELAYED_TIME_FOR_WIFI_ON_KEY,
                                SCHEDULER_SYNC_DELAYED_TIME_FOR_WIFI_ON_DEFAULT_VALUE));
                sl.add(sp);
                saveScheduleData(c, gp, sl);
            } else {
                //empty
            }
        }
        return sl;
    }

    final static public ArrayList<ScheduleItem> buildScheduleListV2(GlobalParameters gp, String v2_data) {
        ArrayList<ScheduleItem> sl = new ArrayList<ScheduleItem>();
        String[] sd_array = v2_data.split("\n");
        int nc=0;
        for (String sd_sub : sd_array) {
            if (sd_sub.equals("end")) break;
            String[] sub_array = sd_sub.split("\t");
            if (sub_array.length >= 14) {
                for (String item : sub_array) item = item.replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                ScheduleItem si = new ScheduleItem();
                si.scheduleEnabled = sub_array[0].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.scheduleName = sub_array[1].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                nc++;
                if (si.scheduleName==null || si.scheduleName.equals("")) si.scheduleName="NO NAME"+nc;
                if (sub_array[2].length() > 0)
                    si.schedulePosition = Integer.valueOf(sub_array[2].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.scheduleType = sub_array[3].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleHours = sub_array[4].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleMinutes = sub_array[5].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleDayOfTheWeek = sub_array[6].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
//                si.scheduleIntervalFirstRunImmed = sub_array[7].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[8].length() > 0)
                    si.scheduleLastExecTime = Long.valueOf(sub_array[8].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.syncTaskList = sub_array[9].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncGroupList = sub_array[10].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncWifiOnBeforeStart = sub_array[11].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.syncWifiOffAfterEnd = sub_array[12].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[13].length() > 0)
                    si.syncDelayAfterWifiOn = Integer.valueOf(sub_array[13].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));

                if (!si.syncTaskList.equals("")) si.syncAutoSyncTask=false;

                if (si.scheduleLastExecTime == 0)
                    si.scheduleLastExecTime = System.currentTimeMillis();

                sl.add(si);
            }
        }
        return sl;
    }


    final static public ArrayList<ScheduleItem> buildScheduleListV3(GlobalParameters gp, String v3_data) {
        ArrayList<ScheduleItem> sl = new ArrayList<ScheduleItem>();
        String[] sd_array = v3_data.split(SCHEDULER_SEPARATOR_ENTRY);
        int nc=0;
        for (String sd_sub : sd_array) {
            if (sd_sub.equals("end")) break;
            String[] sub_array = sd_sub.split(SCHEDULER_SEPARATOR_ITEM);
            if (sub_array.length >= 14) {
                for (String item : sub_array) item = item.replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                ScheduleItem si = new ScheduleItem();
                si.scheduleEnabled = sub_array[0].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.scheduleName = sub_array[1].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                nc++;
                if (si.scheduleName==null || si.scheduleName.equals("")) si.scheduleName="NO NAME"+nc;

                if (sub_array[2].length() > 0)
                    si.schedulePosition = Integer.valueOf(sub_array[2].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.scheduleType = sub_array[3].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleHours = sub_array[4].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleMinutes = sub_array[5].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleDayOfTheWeek = sub_array[6].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
//                si.scheduleIntervalFirstRunImmed = sub_array[7].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[8].length() > 0)
                    si.scheduleLastExecTime = Long.valueOf(sub_array[8].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.syncTaskList = sub_array[9].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncGroupList = sub_array[10].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncWifiOnBeforeStart = sub_array[11].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.syncWifiOffAfterEnd = sub_array[12].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[13].length() > 0)
                    si.syncDelayAfterWifiOn = Integer.valueOf(sub_array[13].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));

                if (sub_array.length >= 15 && sub_array[14]!=null && sub_array[14].length() > 0)
                    si.scheduleDay = sub_array[14].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");

                if (!si.syncTaskList.equals("")) si.syncAutoSyncTask=false;

                if (si.scheduleLastExecTime == 0)
                    si.scheduleLastExecTime = System.currentTimeMillis();

                sl.add(si);
            }
        }
        return sl;
    }

    final static public ArrayList<ScheduleItem> buildScheduleListV4(GlobalParameters gp, String v4_data) {
        ArrayList<ScheduleItem> sl = new ArrayList<ScheduleItem>();
        String[] sd_array = v4_data.split(SCHEDULER_SEPARATOR_ENTRY);
        int nc=0;
        for (String sd_sub : sd_array) {
            if (sd_sub.equals("end")) break;
            String[] sub_array = sd_sub.split(SCHEDULER_SEPARATOR_ITEM);
            if (sub_array.length >= 14) {
                for (String item : sub_array) item = item.replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                ScheduleItem si = new ScheduleItem();
                si.scheduleEnabled = sub_array[0].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.scheduleName = sub_array[1].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                nc++;
                if (si.scheduleName==null || si.scheduleName.equals("")) si.scheduleName="NO NAME"+nc;

                if (sub_array[2].length() > 0)
                    si.schedulePosition = Integer.valueOf(sub_array[2].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.scheduleType = sub_array[3].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleHours = sub_array[4].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleMinutes = sub_array[5].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleDayOfTheWeek = sub_array[6].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
//                si.scheduleIntervalFirstRunImmed = sub_array[7].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[8].length() > 0)
                    si.scheduleLastExecTime = Long.valueOf(sub_array[8].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.syncTaskList = sub_array[9].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncGroupList = sub_array[10].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncWifiOnBeforeStart = sub_array[11].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.syncWifiOffAfterEnd = sub_array[12].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[13].length() > 0)
                    si.syncDelayAfterWifiOn = Integer.valueOf(sub_array[13].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));

                if (sub_array.length >= 15 && sub_array[14]!=null && sub_array[14].length() > 0)
                    si.scheduleDay = sub_array[14].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");

                if (sub_array.length >= 16 && sub_array[15]!=null && sub_array[15].length() > 0)
                    si.syncAutoSyncTask = sub_array[15].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (!si.syncTaskList.equals("")) si.syncAutoSyncTask=false;

                if (si.scheduleLastExecTime == 0)
                    si.scheduleLastExecTime = System.currentTimeMillis();

                sl.add(si);
            }
        }
        return sl;
    }

    final static public ArrayList<ScheduleItem> buildScheduleListV5(GlobalParameters gp, String v5_data) {
        ArrayList<ScheduleItem> sl = new ArrayList<ScheduleItem>();
        String[] sd_array = v5_data.split(SCHEDULER_SEPARATOR_ENTRY);
        int nc=0;
        for (String sd_sub : sd_array) {
            if (sd_sub.equals("end")) break;
            String[] sub_array = sd_sub.split(SCHEDULER_SEPARATOR_ITEM);
            if (sub_array.length >= 14) {
                for (String item : sub_array) item = item.replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                ScheduleItem si = new ScheduleItem();
                si.scheduleEnabled = sub_array[0].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.scheduleName = sub_array[1].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                nc++;
                if (si.scheduleName==null || si.scheduleName.equals("")) si.scheduleName="NO NAME"+nc;

                if (sub_array[2].length() > 0)
                    si.schedulePosition = Integer.valueOf(sub_array[2].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.scheduleType = sub_array[3].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleHours = sub_array[4].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleMinutes = sub_array[5].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.scheduleDayOfTheWeek = sub_array[6].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
//                si.scheduleIntervalFirstRunImmed = sub_array[7].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[8].length() > 0)
                    si.scheduleLastExecTime = Long.valueOf(sub_array[8].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));
                si.syncTaskList = sub_array[9].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncGroupList = sub_array[10].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                si.syncWifiOnBeforeStart = sub_array[11].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                si.syncWifiOffAfterEnd = sub_array[12].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (sub_array[13].length() > 0)
                    si.syncDelayAfterWifiOn = Integer.valueOf(sub_array[13].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, ""));

                if (sub_array.length >= 15 && sub_array[14]!=null && sub_array[14].length() > 0)
                    si.scheduleDay = sub_array[14].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");

                if (sub_array.length >= 16 && sub_array[15]!=null && sub_array[15].length() > 0)
                    si.syncAutoSyncTask = sub_array[15].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "").equals("1") ? true : false;
                if (!si.syncTaskList.equals("")) si.syncAutoSyncTask=false;

                if (sub_array.length >= 17 && sub_array[16]!=null && sub_array[16].length() > 0) {
                    try {
                        si.syncOverrideOptionCharge = sub_array[16].replace(SCHEDULER_SEPARATOR_DUMMY_DATA, "");
                    } catch(Exception e) {}
                }

                if (si.scheduleLastExecTime == 0)
                    si.scheduleLastExecTime = System.currentTimeMillis();

                sl.add(si);
            }
        }
        return sl;
    }

    final static public ScheduleItem copyScheduleData(GlobalParameters gp, ScheduleItem sp) {
        ScheduleItem n_sp = new ScheduleItem();
        n_sp.scheduleDayOfTheWeek = sp.scheduleDayOfTheWeek;
        n_sp.scheduleDay = sp.scheduleDay;
        n_sp.scheduleHours = sp.scheduleHours;
//        n_sp.scheduleIntervalFirstRunImmed = sp.scheduleIntervalFirstRunImmed;
        n_sp.scheduleLastExecTime = sp.scheduleLastExecTime;
        n_sp.scheduleMinutes = sp.scheduleMinutes;
        n_sp.scheduleType = sp.scheduleType;
        n_sp.syncDelayAfterWifiOn = sp.syncDelayAfterWifiOn;
        n_sp.syncTaskList = sp.syncTaskList;
        n_sp.syncWifiOffAfterEnd = sp.syncWifiOffAfterEnd;
        n_sp.syncWifiOnBeforeStart = sp.syncWifiOnBeforeStart;
        n_sp.syncOverrideOptionCharge=sp.syncOverrideOptionCharge;
        return n_sp;
    }

    final static public void removeSyncTaskFromSchedule(GlobalParameters gp, CommonUtilities cu, ArrayList<ScheduleItem> sl, String delete_task_name) {
        for (ScheduleItem si : sl) {
            if (!si.syncTaskList.equals("")&& si.syncTaskList.contains(delete_task_name)) {
                if (si.syncTaskList.indexOf(SYNC_TASK_LIST_SEPARATOR)>0) {//Multiple entry
                    String[] task_list=si.syncTaskList.split(SYNC_TASK_LIST_SEPARATOR);
                    ArrayList<String>n_task_list=new ArrayList<String>();
                    if (task_list!=null) {
                        for(String stn:task_list) {
                            if (!stn.equals(delete_task_name)) n_task_list.add(stn);
                            else {
                                cu.addDebugMsg(1,"I","removeSyncTaskFromSchedule delete sync task from scheule. Schdule="+si.scheduleName+", Task="+stn);
                            }
                        }
                    }
                    if (n_task_list.size()>0) {
                        if (n_task_list.size()==1) si.syncTaskList=n_task_list.get(0);
                        else {
                            String sep="";
                            si.syncTaskList="";
                            for(String item:n_task_list) {
                                si.syncTaskList+=sep+item;
                                sep=SYNC_TASK_LIST_SEPARATOR;
                            }
                        }
                    } else {
                        cu.addDebugMsg(1,"I","removeSyncTaskFromSchedule all sync task list was deleted. Schdule="+si.scheduleName);
                        si.syncTaskList="";
                    }
                } else {
                    if (si.syncTaskList.equals(delete_task_name)) {
                        cu.addDebugMsg(1,"I","removeSyncTaskFromSchedule delete sync task from scheule. Schdule="+si.scheduleName+", Task="+si.syncTaskList);
                        cu.addDebugMsg(1,"I","removeSyncTaskFromSchedule all sync task list was deleted. Schdule="+si.scheduleName);
                        si.syncTaskList="";
                    }
                }
            }
        }
    }

    final static public void renameSyncTaskFromSchedule(GlobalParameters gp, CommonUtilities cu, ArrayList<ScheduleItem> schedule_list, String rename_task_name, String new_name) {
        for (ScheduleItem si : schedule_list) {
            if (!si.syncTaskList.equals("") && si.syncTaskList.contains(rename_task_name)) {
                if (si.syncTaskList.indexOf(SYNC_TASK_LIST_SEPARATOR)>0) {//Multiple entry
                    String[] task_list=si.syncTaskList.split(SYNC_TASK_LIST_SEPARATOR);
                    ArrayList<String>n_task_list=new ArrayList<String>();
                    if (task_list!=null) {
                        for(String stn:task_list) {
                            if (stn.equals(rename_task_name)) {
                                cu.addDebugMsg(1,"I","renameSyncTaskFromSchedule rename sync task from scheule. Schdule="+si.scheduleName+", Task="+stn+", New="+new_name);
                                n_task_list.add(new_name);
                            } else {
                                n_task_list.add(stn);
                            }
                        }
                    }
                    String sep="";
                    si.syncTaskList="";
                    for(String item:n_task_list) {
                        si.syncTaskList+=sep+item;
                        sep=SYNC_TASK_LIST_SEPARATOR;
                    }
                } else {
                    if (si.syncTaskList.equals(rename_task_name)) {
                        cu.addDebugMsg(1,"I","renameSyncTaskFromSchedule rename sync task from scheule. Schdule="+si.scheduleName+", Task="+si.syncTaskList+", New="+new_name);
                        si.syncTaskList=new_name;
                    }
                }
            }
        }
    }


    final static public void saveScheduleData(Context c, GlobalParameters gp, ArrayList<ScheduleItem> sl) {
        saveScheduleData(c, gp,sl,false);
    }

    final static public void saveScheduleData(Context c, GlobalParameters gp, ArrayList<ScheduleItem> sl, boolean use_apply) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        gp.ui.armedSchedule = null;
        String data = scheduleData(sl, Collections.emptyMap());
        if (use_apply) prefs.edit().putString(SCHEDULER_SCHEDULE_SAVED_DATA_V5, data).apply();
        else prefs.edit().putString(SCHEDULER_SCHEDULE_SAVED_DATA_V5, data).commit();
    }

    static boolean saveTaskReferences(Context c, GlobalParameters gp, Map<ScheduleItem, String> changes) {
        try {
            String data = scheduleData(gp.syncScheduleList, changes);
            return PreferenceManager.getDefaultSharedPreferences(c).edit()
                    .putString(SCHEDULER_SCHEDULE_SAVED_DATA_V5, data).commit();
        } catch (RuntimeException failure) {
            return false;
        }
    }

    private static String scheduleData(ArrayList<ScheduleItem> sl, Map<ScheduleItem, String> changes) {
        String data = "";
        for (ScheduleItem si : sl) {
            data += (si.scheduleEnabled ? "1" : "0") + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;     //0
            data += si.scheduleName + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;                      //1
            data += String.valueOf(si.schedulePosition) + SCHEDULER_SEPARATOR_ITEM;             //2
            data += si.scheduleType + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;                      //3
            data += si.scheduleHours + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;                     //4
            data += si.scheduleMinutes + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;                   //5
            data += si.scheduleDayOfTheWeek + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;              //6
            data += "0" + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;//7
            data += String.valueOf(si.scheduleLastExecTime) + SCHEDULER_SEPARATOR_ITEM;         //8
            String refs = changes.get(si);
            data += (refs == null ? si.syncTaskList : refs) + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;                      //9
            data += si.syncGroupList + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;                     //10
            data += (si.syncWifiOnBeforeStart ? "1" : "0") + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;//11
            data += (si.syncWifiOffAfterEnd ? "1" : "0") + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM; //12
            data += String.valueOf(si.syncDelayAfterWifiOn) + SCHEDULER_SEPARATOR_ITEM;         //13
            data += si.scheduleDay + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;                       //14
            data += (si.syncAutoSyncTask ? "1" : "0") + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;    //15
            data += (si.syncOverrideOptionCharge) + SCHEDULER_SEPARATOR_DUMMY_DATA + SCHEDULER_SEPARATOR_ITEM;        //16
            data += SCHEDULER_SEPARATOR_ENTRY;

        }
        data += "end";
        return data;
    }

    final static public long getNextSchedule(ScheduleItem sp) {
        return NextSchedule.time(sp, System.currentTimeMillis(), TimeZone.getDefault());
    }

    static NextSchedule nextSchedules(GlobalParameters gp, ArrayList<ScheduleItem> items) {
        if (gp.ui.armedSchedule != null) return gp.ui.armedSchedule;
        return NextSchedule.select(items, System.currentTimeMillis(), TimeZone.getDefault());
    }

    public static ScheduleItem getScheduleInformation(ArrayList<ScheduleItem> sl, String name) {
        for (ScheduleItem si : sl) {
            if (si.scheduleName.equals(name)) {
                return si;
            }
        }
        return null;
    }

    public static void sendTimerRequest(Context c, String act) {
        Intent intent = new Intent(act);
        intent.setClass(c, SyncReceiver.class);
        c.sendBroadcast(intent);
    }

    //check if schedule name is duplicate in Schedule List
    private static boolean isScheduleDuplicate(ArrayList<ScheduleItem> sl, String name) {
        int count = 0;
        for (ScheduleItem si : sl) {
            if (si.scheduleName.equalsIgnoreCase(name)) count++;
        }
        return count > 1;
    }

    //check if schedule name already exists in the ScheduleList
    //  - called when renaming or copying an existing schedule
    //  - on create a new schedule: called directly to set a unique default new name
    public static boolean isScheduleExists(ArrayList<ScheduleItem> sl, String name) {
        boolean result = false;
        for (ScheduleItem si : sl) {
            if (si.scheduleName.equalsIgnoreCase(name)) result = true;
        }
        return result;
    }

    private static boolean hasScheduleNameInvalidLength(String name) {
        return name.length() > SYNC_TASK_NAME_MAX_LENGTH;
    }

    private static String hasScheduleNameUnusableCharacter(Context c, String name) {
        for(String item:SYNC_TASK_NAME_UNUSABLE_CHARACTER) {
            if (name.contains(item)) return c.getString(R.string.msgs_schedule_list_edit_dlg_error_schedule_name_contains_unusabel_character,item);
        }
        return "";
    }

    //showAllErrors [true]: show all errors with "\n" separator
    //  - called by ScheduleAdapter for display of all name errors in Schedule TAB
    //  - else return error message of first error found in schedule
    //checkDup [false]: Check a NEW schedule name for validity against existing Schedules
    //  - called when rename/dupliacte/create a new schedule
    //checkDup [true]: Check if schedule name is already a duplicate in the ScheduleAdapter (previous versions bug, settings file modification)
    //  - called when editing an existing schedule
    //  - called in the Schedule Adapter to show duplicate entries in Schedule TAB
    //  - called to display/hide the start schedule button
    public static String isValidScheduleName(Context c, GlobalParameters gp, ArrayList<ScheduleItem> sl, String shedule_name, boolean checkDup, boolean showAllErrors) {
        String error_msg="";
        String sep_msg="";

        if (shedule_name.equals("")) {
            error_msg = c.getString(R.string.msgs_schedule_list_edit_dlg_error_sync_list_name_does_not_specified);
            sep_msg = "\n";
            if (!showAllErrors && !error_msg.equals("")) return error_msg;
        } else {
            if (hasScheduleNameInvalidLength(shedule_name)) {
                error_msg = c.getString(R.string.msgs_schedule_list_edit_dlg_error_schedule_name_too_long, SYNC_TASK_NAME_MAX_LENGTH, shedule_name.length());
                sep_msg = "\n";
                if (!showAllErrors && !error_msg.equals("")) return error_msg;
            }

            if (checkDup && isScheduleDuplicate(sl, shedule_name)) {
                error_msg += sep_msg + c.getString(R.string.msgs_schedule_confirm_msg_rename_duplicate_name);
                sep_msg = "\n";
                if (!showAllErrors && !error_msg.equals("")) return error_msg;
            } else if (!checkDup && isScheduleExists(sl, shedule_name)) {
                error_msg += sep_msg + c.getString(R.string.msgs_schedule_confirm_msg_rename_duplicate_name);
                sep_msg = "\n";
                if (!showAllErrors && !error_msg.equals("")) return error_msg;
            }

            String invalid_chars_msg = hasScheduleNameUnusableCharacter(c, shedule_name);
            if (!invalid_chars_msg.equals("")) {
                error_msg += sep_msg + invalid_chars_msg;
                sep_msg = "\n";
                if (!showAllErrors && !error_msg.equals("")) return error_msg;
            }
        }

        return error_msg;
    }

    public static String isValidScheduleItem(Context c, GlobalParameters gp, ArrayList<ScheduleItem> sl, ScheduleItem si, boolean checkDup, boolean showAllErrors) {
        String error_msg="";
        String sep_msg="";

        //check for schedule name errors
        error_msg = isValidScheduleName(c, gp, sl, si.scheduleName, checkDup, showAllErrors);
        if (!error_msg.equals("")) {
            sep_msg = "\n";
            if (!showAllErrors && !error_msg.equals("")) return error_msg;
        }

        //check for schedule sync tasks validity
        boolean schedule_error=false;
        String error_not_found_sync_task_name="";
        String error_sync_task_name="";
        if (si.syncAutoSyncTask) {
            //check if there is at least one autosync task
            if (gp.syncTaskList == null || gp.syncTaskList.size()==0) {
                schedule_error = true;
            } else {
                for(SyncTaskItem sti:gp.syncTaskList) {
                    if (sti.isSyncTaskAuto() && !sti.isSyncTestMode() && !sti.isSyncTaskError()) {
                        schedule_error = false;
                        break;
                    } else {
                        schedule_error = true;
                    }
                }
            }
        } else if (si.syncTaskList.equals("")) {
                //Schedule sync task list is empty
                schedule_error=true;
        } else if (si.syncTaskList.indexOf(SYNC_TASK_LIST_SEPARATOR)>0) {
            //Schedule has multiple sync task names
            String[] stl=si.syncTaskList.split(SYNC_TASK_LIST_SEPARATOR);
            String sep_not_found="", sep_error="";
            for(String stn:stl) {
                SyncTaskItem sti = getSyncTask(gp, stn);
                if (sti==null) {
                    schedule_error=true;
                    error_not_found_sync_task_name+=sep_not_found+stn;//display all not found sync tasks in Schedule Tab entries
                    sep_not_found=",";
                } else if (sti.isSyncTaskError()) {//display sync tasks with errors (invalid name, duplicate, error in master/target folder...)
                    schedule_error=true;
                    error_sync_task_name+=sep_error+stn;
                    sep_error=",";
                }
            }
        } else {
            //schedule has only one sync task name
            SyncTaskItem sti = ScheduleUtil.getSyncTask(gp, si.syncTaskList);
            if (sti==null) {
                schedule_error=true;
                error_not_found_sync_task_name=si.syncTaskList;
            } else if (sti.isSyncTaskError()) {
                schedule_error=true;
                error_sync_task_name=si.syncTaskList;
            }
        }

        if (schedule_error) {
            if (si.syncAutoSyncTask) {
                error_msg+= sep_msg + String.format(c.getString(R.string.msgs_active_sync_prof_not_found));
                if (!showAllErrors && !error_msg.equals("")) return error_msg;
            } else if (si.syncTaskList.equals("")) {
                error_msg+= sep_msg + c.getString(R.string.msgs_scheduler_info_sync_task_list_was_empty);
                if (!showAllErrors && !error_msg.equals("")) return error_msg;
            } else {
                if (!error_not_found_sync_task_name.equals("")) {
                    error_msg+= sep_msg + String.format(c.getString(R.string.msgs_scheduler_info_sync_task_was_not_found), error_not_found_sync_task_name);
                    sep_msg = "\n";
                    if (!showAllErrors && !error_msg.equals("")) return error_msg;
                }
                if (!error_sync_task_name.equals("")) {
                    error_msg+= sep_msg + String.format(c.getString(R.string.msgs_scheduler_info_sync_task_in_error), error_sync_task_name);
                    sep_msg = "\n";
                    if (!showAllErrors && !error_msg.equals("")) return error_msg;
                }
            }
        }

        return error_msg;
    }

    static public SyncTaskItem getSyncTask(GlobalParameters gp, String job_name) {
        for (SyncTaskItem sji : gp.syncTaskList) {
            if (sji.getSyncTaskName().equals(job_name)) {
                return sji;
            }
        }
        return null;
    }

    public static void setSchedulerLastScheduleTime(Context c, long utc) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        prefs.edit().putLong(SCHEDULER_LAST_SCHEDULED_UTC_TIME_KEY, utc).commit();
    }

    public static long getSchedulerLastScheduleTime(Context c) {
        SharedPreferences prefs = PreferenceManager.getDefaultSharedPreferences(c);
        return prefs.getLong(SCHEDULER_LAST_SCHEDULED_UTC_TIME_KEY, 0L);
    }

    //set the next schedule info or schedule error message in bottom of main tabs
    public static void setSchedulerInfo(Context c, GlobalParameters gp, CommonUtilities cu) {
        ArrayList<ScheduleItem> sl = loadScheduleData(c, gp);
        NextSchedule next = gp.settingScheduleSyncEnabled ? nextSchedules(gp, sl) : null;
        boolean schedule_error = next != null && next.hasErrors;
        if (gp.settingScheduleSyncEnabled) {
            for (ScheduleItem si : sl) {
                if (si.scheduleEnabled) {
                    //check for schedule name errors
                    if (si.scheduleName.equals("")) {
                        schedule_error=true;
                        cu.addDebugMsg(1, "I", "setSchedulerInfo Error: schedule name is empty, schedule name=" + "\"" + "\"");
                    } else {
                        if (isScheduleDuplicate(sl, si.scheduleName)) {
                            schedule_error=true;
                            cu.addDebugMsg(1, "I", "setSchedulerInfo Error: schedule name is duplicate, schedule name=" + "\"" + si.scheduleName + "\"");
                        }
                        if (!hasScheduleNameUnusableCharacter(c, si.scheduleName).equals("")) {
                            schedule_error=true;
                            cu.addDebugMsg(1, "I", "setSchedulerInfo Error: schedule name has non valid chars, schedule name=" + "\"" + si.scheduleName + "\"");
                        }
                    }

                    //check for errors in schedule sync task list
                    if (si.syncAutoSyncTask) {
                        //NOP
                    } else {
                        String error_sched_name="", error_task_name="";
                        if (!si.syncTaskList.equals("")) {
                            if (si.syncTaskList.indexOf(SYNC_TASK_LIST_SEPARATOR)>0) {
                                String[] stl=si.syncTaskList.split(SYNC_TASK_LIST_SEPARATOR);
                                String sep="";
                                for(String stn:stl) {
                                    SyncTaskItem sti = getSyncTask(gp, stn);
                                    if (sti==null || sti.isSyncTaskError()) {
                                        schedule_error=true;
                                        error_task_name+= sep + "\"" + stn + "\"";//display all not found task names in the debug message
                                        error_sched_name="\""+si.scheduleName+"\"";
                                        sep = ", ";
                                    }
                                }
                            } else {
                                SyncTaskItem sti = getSyncTask(gp, si.syncTaskList);
                                if (sti==null || sti.isSyncTaskError()) {
                                    schedule_error=true;
                                    error_task_name="\""+si.syncTaskList+"\"";
                                    error_sched_name="\""+si.scheduleName+"\"";
                                }
                            }
                        } else {
                            schedule_error=true;
                            error_task_name= "\""+ si.syncTaskList+ "\"";
                            error_sched_name="\""+ si.scheduleName+ "\"";
                        }

                        if (!error_sched_name.equals("")) cu.addDebugMsg(1,"I", "setSchedulerInfo Error: invalid tasks in schedule, schedule name=" + error_sched_name + "; task name=" + error_task_name);
                    }
                }
            }
        }

        gp.ui.scheduleErrorText = schedule_error ? c.getString(R.string.msgs_scheduler_info_next_schedule_main_error) : "";
        if (gp.ui.scheduleErrorView != null) {
            gp.ui.scheduleErrorView.setText(gp.ui.scheduleErrorText);
            gp.ui.scheduleErrorView.setTextColor(gp.themeColorList.text_color_warning);
            gp.ui.scheduleErrorView.setVisibility(schedule_error ? TextView.VISIBLE : TextView.GONE);
        }
        showNextSchedule(c, gp, next);
    }

    static void showNextSchedule(Context c, GlobalParameters gp, NextSchedule next) {
        if (gp.settingScheduleSyncEnabled && gp.ui.scheduleAlarmFailed) {
            gp.ui.scheduleInfoText = c.getString(R.string.msgs_scheduler_alarm_failed);
        } else if (next != null && next.time != NextSchedule.NONE) {
            gp.ui.scheduleInfoText = c.getString(R.string.msgs_scheduler_info_next_schedule_main_info,
                    StringUtil.convDateTimeTo_YearMonthDayHourMin(next.time), next.names);
        } else {
            gp.ui.scheduleInfoText = c.getString(next != null && next.hasErrors
                    ? R.string.msgs_schedule_sync_enabled_schedule_not_found : R.string.msgs_scheduler_info_schedule_disabled);
        }
        if (gp.ui.scheduleInfoView != null) gp.ui.scheduleInfoView.setText(gp.ui.scheduleInfoText);
    }

    static String buildSchedulerNextInfo(Context c, ScheduleItem sp, NextSchedule next) {
        if (!sp.scheduleEnabled) return c.getString(R.string.msgs_scheduler_info_schedule_disabled);
        long time = next.timeFor(sp.scheduleName);
        if (time == NextSchedule.NONE) return "";
        return c.getString(R.string.msgs_scheduler_info_schedule_enabled) + ", "
                + c.getString(R.string.msgs_scheduler_info_next_schedule_time, StringUtil.convDateTimeTo_YearMonthDayHourMin(time));
    }
}
