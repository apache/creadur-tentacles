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

import java.io.File;
import java.net.URI;

public class Reports {
    private static final String REPORT_DIRECTORY = "reports/";

    public String licenses(final Archive archive) {
        return link(archive.getUri(), ".licenses.html");
    }

    public String notices(final Archive archive) {
        return link(archive.getUri(), ".notices.html");
    }

    /**
     * @param archive archive to report on.
     * @return relative path from the reports of the given archive back to the output directory.
     */
    public String root(final Archive archive) {
        return root(archive.getUri());
    }

    /**
     * Reports keep the directory structure of the repository. Flattening the path into a single
     * file name would exceed the maximum length of a file name.
     *
     * @param uri    archive URI relative to the repository directory.
     * @param suffix suffix of the report file.
     * @return link to the report relative to the output directory.
     */
    static String link(final URI uri, final String suffix) {
        return REPORT_DIRECTORY + uri + suffix;
    }

    static String root(final URI uri) {
        final long depth = link(uri, "").chars().filter(c -> c == '/').count();
        return "../".repeat((int) depth);
    }

    /**
     * @param outputDirectory output directory.
     * @param link            link to a report relative to the output directory.
     * @return file the link points to, links are URL-encoded whereas files are not.
     */
    static File file(final File outputDirectory, final String link) {
        return new File(outputDirectory, URI.create(link).getPath());
    }

}
