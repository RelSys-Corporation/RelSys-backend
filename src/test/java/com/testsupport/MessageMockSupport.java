package com.testsupport;

import com.domain.system.message.Message;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.nullable;

/**
 * Stubs static {@link Message#format} calls for pure unit tests that do not boot Hibernate/Panache.
 */
public final class MessageMockSupport {
    private MessageMockSupport() {}

    public static MockedStatic<Message> mockMessageFormat() {
        MockedStatic<Message> mocked = Mockito.mockStatic(Message.class);
        mocked.when(() -> Message.format(any(Message.Type.class), any(Message.Entity.class), ArgumentMatchers.<Object[]>any()))
                .thenAnswer(inv -> {
                    Message.Type type = inv.getArgument(0);
                    Message.Entity entity = inv.getArgument(1);
                    return type.name() + ":" + entity.name();
                });
        mocked.when(() -> Message.format(any(Message.Type.class), any(Message.Entity.class), nullable(Message.Property.class), ArgumentMatchers.<Object[]>any()))
                .thenAnswer(inv -> {
                    Message.Type type = inv.getArgument(0);
                    Message.Entity entity = inv.getArgument(1);
                    Message.Property prop = inv.getArgument(2);
                    return type.name() + ":" + entity.name() + ":" + prop;
                });
        return mocked;
    }
}
