/*
 * Created by Sodinger on 2026-11-26.
 * - Reads project-info.properties and exposes groupId/artifactId/version.
 * Copyright (c) 2026, Sodinger.
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package us.deathmarine.luyten;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class ProjectInfoTool {

    private static final Properties props = new Properties();

    static {
        try (InputStream is = ProjectInfoTool.class.getResourceAsStream("/resources/project-info.properties")) {
            if (is != null) {
                props.load(is);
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

    // 测试
    public static void main(String[] args) {
        System.out.println("groupId：" + getGroupId());
        System.out.println("artifactId：" + getArtifactId());
        System.out.println("version：" + getVersion());
    }
}
