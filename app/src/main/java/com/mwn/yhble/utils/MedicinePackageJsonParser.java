package com.mwn.yhble.utils;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.mwn.yhble.model.MedicinePackage;
import java.lang.reflect.Type;
import java.util.List;

public class MedicinePackageJsonParser {
    private static final Gson gson = new Gson();

    public static String toJson(List<MedicinePackage> packages) {
        return gson.toJson(packages);
    }

    public static List<MedicinePackage> fromJson(String json) {
        Type listType = new TypeToken<List<MedicinePackage>>(){}.getType();
        return gson.fromJson(json, listType);
    }
}