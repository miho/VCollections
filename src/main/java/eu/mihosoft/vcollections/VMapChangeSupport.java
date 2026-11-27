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
import java.util.Collections;
import java.util.List;
import java.util.Map.Entry;
import vjavax.observer.Subscription;

import eu.mihosoft.vcollections.VMapChangeListener;
import eu.mihosoft.vcollections.VMapChangeEvent;

/**
 * Map change support for managing and notifying listeners.
 *
 * @author Michael Hoffer <info@michaelhoffer.de>
 */
public final class VMapChangeSupport<K, V> implements VMapObservable<K, V> {

    private final List<VMapChangeListener<K, V>> listeners = new ArrayList<>();
    private List<VMapChangeListener<K, V>> preparers = Collections.emptyList();

    Subscription observePreparation(VMapChangeListener<K, V> listener) {
        if (preparers.isEmpty()) preparers = new ArrayList<>();
        List<VMapChangeListener<K, V>> registrations = preparers;
        VMapChangeListener<K, V> subscription = listener::onChange;
        registrations.add(subscription);
        return () -> registrations.remove(subscription);
    }

    @Override
    public Subscription addChangeListener(VMapChangeListener<K, V> l) {
        listeners.add(l);
        return () -> listeners.remove(l);
    }

    @Override
    public boolean removeChangeListener(VMapChangeListener<K, V> l) {
        return listeners.remove(l);
    }

    public void fireEvent(VMapChangeEvent<K, V> evt) {
        List<VMapChangeListener<K, V>> toNotify = new ArrayList<>(listeners);
        Throwable failure = preparers.isEmpty() ? null : notify(new ArrayList<>(preparers), evt, null);
        failure = notify(toNotify, evt, failure);
        if (failure instanceof RuntimeException) throw (RuntimeException) failure;
        if (failure instanceof Error) throw (Error) failure;
    }

    private Throwable notify(List<VMapChangeListener<K, V>> callbacks, VMapChangeEvent<K, V> evt, Throwable failure) {
        for (VMapChangeListener<K, V> l : callbacks) {
            try {
                l.onChange(evt);
            } catch (RuntimeException | Error ex) {
                if (failure == null) failure = ex;
                else if (failure != ex) failure.addSuppressed(ex);
            }
        }
        return failure;
    }

    public boolean hasListeners() {
        return !listeners.isEmpty() || !preparers.isEmpty();
    }
}
