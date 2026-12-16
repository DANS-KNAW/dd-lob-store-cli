/*
 * Copyright (C) 2026 DANS - Data Archiving and Networked Services (info@dans.knaw.nl)
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package nl.knaw.dans.lobstorecli.command;

import java.util.Collection;
import java.util.Iterator;
import java.util.Set;
import java.util.TreeSet;

/**
 * The completion candidates of the Data Station arguments: the Data Stations in the configuration. Picocli creates an instance of this class when it
 * builds the command line, before the configuration is applied, and only iterates over it when it generates the completion script or the help. The
 * names are therefore set on the class, after the configuration has been loaded. They do not restrict the values that are accepted.
 */
public class DatastationCandidates implements Iterable<String> {
    private static Set<String> datastations = Set.of();

    public static void setDatastations(Collection<String> datastations) {
        DatastationCandidates.datastations = new TreeSet<>(datastations);
    }

    @Override
    public Iterator<String> iterator() {
        return datastations.iterator();
    }
}
