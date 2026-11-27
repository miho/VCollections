/*
 * Copyright 2017-2019 Michael Hoffer <info@michaelhoffer.de>. All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without modification, are
 * permitted provided that the following conditions are met:
 *
 *    1. Redistributions of source code must retain the above copyright notice, this list of
 *       conditions and the following disclaimer.
 *
 *    2. Redistributions in binary form must reproduce the above copyright notice, this list
 *       of conditions and the following disclaimer in the documentation and/or other materials
 *       provided with the distribution.
 *
 * If you use this software for scientific research then please cite the following publication(s):
 *
 * M. Hoffer, C. Poliwoda, & G. Wittum. (2013). Visual reflection library:
 * a framework for declarative GUI programming on the Java platform.
 * Computing and Visualization in Science, 2013, 16(4),
 * 181–192. http://doi.org/10.1007/s00791-014-0230-y
 *
 * THIS SOFTWARE IS PROVIDED BY Michael Hoffer <info@michaelhoffer.de> "AS IS" AND ANY EXPRESS OR IMPLIED
 * WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED WARRANTIES OF MERCHANTABILITY AND
 * FITNESS FOR A PARTICULAR PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL Michael Hoffer <info@michaelhoffer.de> OR
 * CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR
 * SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON
 * ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING
 * NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF
 * ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 *
 * The views and conclusions contained in the software and documentation are those of the
 * authors and should not be interpreted as representing official policies, either expressed
 * or implied, of Michael Hoffer <info@michaelhoffer.de>.
 */
package eu.mihosoft.vcollections;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

public class VCollectionPreparationTest {
    @Test
    public void mapPreparationReceivesTheSameCommittedEventBeforeEarlierPublicListeners() {
        VMap<String, Integer> map = VMap.newInstance(new LinkedHashMap<>());
        List<VMapChangeEvent<String, Integer>> prepared = new ArrayList<>();
        List<VMapChangeEvent<String, Integer>> delivered = new ArrayList<>();
        map.addChangeListener(event -> {
            assertEquals(Integer.valueOf(1), event.source().get("key"));
            assertSame(prepared.get(0), event);
            delivered.add(event);
        });
        VCollectionPreparation.observe(map, prepared::add).get();

        map.put("key", 1);

        assertEquals(1, delivered.size());
        assertSame(map, delivered.get(0).source());
    }

    @Test
    public void setPreparationPrecedesEarlierPublicListenersAcrossReentrantWritableAndViewEvents() {
        VSet<Integer> set = VSet.checked(Integer.class, 2);
        VSet<Integer> view = set.asUnmodifiable();
        List<String> order = new ArrayList<>();
        List<VSetChangeEvent<Integer>> preparedView = new ArrayList<>();
        set.addChangeListener(event -> {
            int member = event.added().iterator().next();
            order.add("public " + member);
            if (member == 1) set.add(2);
        });
        view.addChangeListener(event -> {
            assertSame(view, event.source());
            int member = event.added().iterator().next();
            assertSame(preparedView.get(member - 1), event);
            order.add("view " + member);
        });
        VCollectionPreparation.observe(view, event -> {
            preparedView.add(event);
            order.add("prepare " + event.added().iterator().next());
        }).get();

        set.add(1);

        assertEquals(Arrays.asList("prepare 1", "public 1", "prepare 2", "public 2", "view 2", "view 1"), order);
    }
}
