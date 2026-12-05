/*
 * Created by Sodinger on 2026-11-26.
 * - Reads project-info.properties and exposes groupId/artifactId/version.
 * Modified by Sodinger on 2026-12-05:
 * - Load project-info.properties as UTF-8 so Chinese metadata (description) is not mojibake.
 * Modified by Sodinger on 2026-12-04:
 * - Added getAuthor/getDescription/getUrl accessors for the new project metadata properties.
 * Copyright (c) 2026, Sodinger.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package us.deathmarine.luyten;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public class ProjectInfoTool {

    private static final Properties props = new Properties();

    static {
        try (InputStream is = ProjectInfoTool.class.getResourceAsStream("/resources/project-info.properties")) {
            if (is != null) {
                props.load(new InputStreamReader(is, StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static String getGroupId() {
        return props.getProperty("project.groupId");
    }

    public static String getArtifactId() {
        return props.getProperty("project.artifactId");
    }

    public static String getVersion() {
        return props.getProperty("project.version");
    }

    public static String getAuthor() {
        return props.getProperty("project.author");
    }

    public static String getDescription() {
        return props.getProperty("project.description");
    }
    
    public static String getUrl() {
        return props.getProperty("project.url");
    }

    // 测试
    public static void main(String[] args) {
        System.out.println("groupId：" + getGroupId());
        System.out.println("artifactId：" + getArtifactId());
        System.out.println("version：" + getVersion());
        System.out.println("author：" + getAuthor());
        System.out.println("desc：" + getDescription());
        System.out.println("url：" + getUrl());
    }
}
