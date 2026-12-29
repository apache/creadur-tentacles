/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */
package org.apache.creadur.tentacles;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.File;
import java.net.URI;

import org.junit.Test;

public class ReportsTest {

    private static final String SUFFIX = ".licenses.html";

    @Test
    public void linkKeepsTheDirectoryStructure() {
        assertThat(Reports.link(URI.create("org/apache/rat/rat-0.11.jar"), SUFFIX))
                .isEqualTo("reports/org/apache/rat/rat-0.11.jar.licenses.html");
    }

    @Test
    public void rootLeadsBackToTheOutputDirectory() {
        assertThat(Reports.root(URI.create("rat.jar"))).isEqualTo("../");
        assertThat(Reports.root(URI.create("org/apache/rat.jar"))).isEqualTo("../../../");
    }

    @Test
    public void fileNameIsNotUrlEncoded() {
        final File output = new File("output");

        assertThat(Reports.file(output, Reports.link(URI.create("org/my%20rat.jar"), SUFFIX)))
                .isEqualTo(new File(output, "reports/org/my rat.jar.licenses.html"));
    }
}
