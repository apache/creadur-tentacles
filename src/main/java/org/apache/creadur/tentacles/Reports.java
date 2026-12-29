/**
 * Licensed to the Apache Software Foundation (ASF) under one
 * or more contributor license agreements.  See the NOTICE file
 * distributed with this work for additional information
 * regarding copyright ownership.  The ASF licenses this file
 *  to you under the Apache License, Version 2.0 (the
 * "License"); you may not use this file except in compliance
 *  with the License.  You may obtain a copy of the License at
 *
 *   http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */
package org.apache.creadur.tentacles;

import java.net.URI;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class Reports {
    /**
     * Some file systems allow less than the usual 255 bytes per file name, eCryptfs is limited
     * to 143. The remaining characters are reserved for the suffix and a number.
     */
    static final int MAX_BASE_NAME_LENGTH = 120;

    private static final String INVALID_CHARACTERS = "[^A-Za-z0-9._+-]";

    private final Map<URI, String> baseNames = new HashMap<>();
    private final Set<String> usedNames = new HashSet<>();

    public String licenses(final Archive archive) {
        return baseName(archive.getUri()) + ".licenses.html";
    }

    public String notices(final Archive archive) {
        return baseName(archive.getUri()) + ".notices.html";
    }

    /**
     * @param uri archive URI relative to the repository directory.
     * @return name that is unique for the given URI, a number is appended if necessary.
     */
    String baseName(final URI uri) {
        return this.baseNames.computeIfAbsent(uri, key -> {
            final String name = flatten(key);
            String unique = name;
            for (int i = 2; !this.usedNames.add(unique); i++) {
                unique = name + "-" + i;
            }
            return unique;
        });
    }

    /**
     * Flattens the path into a single name. If the name is too long the leading directories are
     * abbreviated to their first character, but only as many as necessary.
     */
    private static String flatten(final URI uri) {
        final String[] segments = uri.getPath().split("/");
        String name = join(segments);
        for (int i = 0; i < segments.length - 1 && name.length() > MAX_BASE_NAME_LENGTH; i++) {
            if (!segments[i].isEmpty()) {
                segments[i] = segments[i].substring(0, 1);
            }
            name = join(segments);
        }
        // keep the end of the name as it contains the artifact's version and type
        return name.substring(Math.max(0, name.length() - MAX_BASE_NAME_LENGTH));
    }

    private static String join(final String... segments) {
        return String.join(".", segments).replaceAll(INVALID_CHARACTERS, "_");
    }

}
