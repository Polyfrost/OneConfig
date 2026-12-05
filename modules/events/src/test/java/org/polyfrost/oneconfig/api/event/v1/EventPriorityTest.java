/*
 * This file is part of OneConfig.
 * OneConfig - Next Generation Config Library for Minecraft: Java Edition
 * Copyright (C) 2021~2026 Polyfrost.
 *   <https://polyfrost.org> <https://github.com/Polyfrost/>
 *
 * DO NOT ALTER OR REMOVE COPYRIGHT NOTICES OR THIS FILE HEADER.
 *
 *   OneConfig is licensed under the terms of version 3 of the GNU Lesser
 * General Public License as published by the Free Software Foundation, AND
 * under the Additional Terms Applicable to OneConfig, as published by Polyfrost,
 * either version 1.0 of the Additional Terms, or (at your option) any later
 * version.
 *
 *   This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 *   You should have received a copy of the GNU Lesser General Public
 * License.  If not, see <https://www.gnu.org/licenses/>. You should
 * have also received a copy of the Additional Terms Applicable
 * to OneConfig, as published by Polyfrost. If not, see
 * <https://polyfrost.org/legal/oneconfig/additional-terms>
 */

package org.polyfrost.oneconfig.api.event.v1;

import org.junit.jupiter.api.Test;
import org.polyfrost.oneconfig.api.event.v1.events.Event;
import org.polyfrost.oneconfig.api.event.v1.invoke.EventHandler;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EventPriorityTest {
    @Test
    void handlersRunByPriorityThenRegistrationOrder() {
        List<String> calls = new ArrayList<>();
        List<EventHandler<OrderEvent>> registered = new ArrayList<>();
        String[] names = {"A", "B", "C", "D", "E", "F", "G"};
        int[] priorities = {0, 0, 5, 0, 5, -1, 0};
        for (int i = 0; i < names.length; i++) {
            String name = names[i];
            int priority = priorities[i];
            EventHandler<OrderEvent> handler = new EventHandler<OrderEvent>() {
                @Override
                public boolean handle(OrderEvent event) {
                    calls.add(name);
                    return false;
                }

                @Override
                public Class<OrderEvent> getEventClass() {
                    return OrderEvent.class;
                }

                @Override
                public int getPriority() {
                    return priority;
                }
            };
            registered.add(handler.register());
        }

        EventManager.INSTANCE.post(new OrderEvent());
        registered.forEach(EventHandler::unregister);

        assertEquals(Arrays.asList("C", "E", "A", "B", "D", "G", "F"), calls);
    }

    public static final class OrderEvent implements Event {
    }
}
