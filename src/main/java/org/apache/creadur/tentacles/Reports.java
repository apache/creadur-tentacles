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
import java.nio.charset.StandardCharsets;
import java.util.UUID;

public class Reports {
    /**
     * Most file systems limit a single file name to 255 bytes, stay well below that.
     */
    static final int MAX_FILE_NAME_LENGTH = 200;

    public String licenses(final Archive archive) {
        return fileName(archive.getUri(), ".licenses.html");
    }

    public String notices(final Archive archive) {
        return fileName(archive.getUri(), ".notices.html");
    }

    /**
     * Flattens the given archive URI into a single file name. Names that would be too long
     * are shortened and prefixed with a hash of the full URI in order to keep them unique.
     *
     * @param uri    archive URI relative to the repository directory.
     * @param suffix suffix of the report file.
     * @return file name with at most {@link #MAX_FILE_NAME_LENGTH} characters.
     */
    static String fileName(final URI uri, final String suffix) {
        final String path = uri.toString();
        final String name = path.replace('/', '.');
        if (name.length() + suffix.length() <= MAX_FILE_NAME_LENGTH) {
            return name + suffix;
        }

        final String prefix =
                UUID.nameUUIDFromBytes(path.getBytes(StandardCharsets.UTF_8)) + "-";
        final int remaining = MAX_FILE_NAME_LENGTH - prefix.length() - suffix.length();
        // keep the end of the name as it contains the artifact's name and version
        return prefix + name.substring(name.length() - remaining) + suffix;
    }

}
