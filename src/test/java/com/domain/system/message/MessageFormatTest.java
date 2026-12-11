package com.domain.system.message;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import io.quarkus.hibernate.orm.panache.PanacheQuery;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@Tag("unit")
class MessageFormatTest {

    private static Message message(String name, String content) {
        Message m = new Message();
        m.name = name;
        m.content = content;
        return m;
    }

    private static MessageEntity entity(String name, String label, String article) {
        MessageEntity e = new MessageEntity();
        e.name = name;
        e.label = label;
        e.article = article;
        return e;
    }

    private static MessageProperty property(String name, String label, String article, String suffix) {
        MessageProperty p = new MessageProperty();
        p.name = name;
        p.label = label;
        p.article = article;
        p.suffix = suffix;
        return p;
    }

    @SuppressWarnings("unchecked")
    private static void stubCatalog(
            MockedStatic<PanacheEntityBase> panacheMock,
            MockedStatic<MessageEntity> entityMock,
            MockedStatic<MessageProperty> propertyMock
    ) {
        Map<String, Message> messages = Map.of(
                "REQUIRED_ARGUMENT", message("REQUIRED_ARGUMENT", "{0} precisa ser informado."),
                "NOT_FOUND", message("NOT_FOUND", "{0} ({1}) não encontrado."),
                "SHOULD_HAVE", message("SHOULD_HAVE", "{0} precisa ter {1}."),
                "APOSTROPHE", message("APOSTROPHE", "{0} não é 'válido' para {1}.")
        );
        messages.forEach((name, msg) -> {
            PanacheQuery<PanacheEntityBase> query = mock(PanacheQuery.class);
            when(query.firstResultOptional()).thenReturn(Optional.of(msg));
            panacheMock.when(() -> PanacheEntityBase.find(eq("name = ?1"), eq(name))).thenReturn(query);
        });

        MessageEntity product = entity("PRODUCT", "produto", "o");
        MessageEntity sale = entity("SALE", "venda", "a");
        entityMock.when(() -> MessageEntity.getByNameOrThrow("PRODUCT")).thenReturn(product);
        entityMock.when(() -> MessageEntity.getByNameOrThrow("SALE")).thenReturn(sale);

        MessageProperty price = property("PRICE", "preço", "o", "d");
        MessageProperty amount = property("AMOUNT", "quantidade", "a", "d");
        propertyMock.when(() -> MessageProperty.getByNameOrThrow("PRICE")).thenReturn(price);
        propertyMock.when(() -> MessageProperty.getByNameOrThrow("AMOUNT")).thenReturn(amount);
    }

    @Test
    void shouldFormatEntityMessageWithArticle() {
        try (MockedStatic<PanacheEntityBase> panacheMock = Mockito.mockStatic(PanacheEntityBase.class);
             MockedStatic<MessageEntity> entityMock = Mockito.mockStatic(MessageEntity.class);
             MockedStatic<MessageProperty> propertyMock = Mockito.mockStatic(MessageProperty.class)) {
            stubCatalog(panacheMock, entityMock, propertyMock);

            String result = Message.format(Message.Type.REQUIRED_ARGUMENT, Message.Entity.PRODUCT);

            assertEquals("O produto precisa ser informado.", result);
        }
    }

    @Test
    void shouldOmitArticleWhenTypeIsNoArticle() {
        try (MockedStatic<PanacheEntityBase> panacheMock = Mockito.mockStatic(PanacheEntityBase.class);
             MockedStatic<MessageEntity> entityMock = Mockito.mockStatic(MessageEntity.class);
             MockedStatic<MessageProperty> propertyMock = Mockito.mockStatic(MessageProperty.class)) {
            stubCatalog(panacheMock, entityMock, propertyMock);

            String result = Message.format(Message.Type.NOT_FOUND, Message.Entity.PRODUCT, 42);

            assertEquals("Produto (42) não encontrado.", result);
        }
    }

    @Test
    void shouldComposePropertyWithSuffixAndEntityArticle() {
        try (MockedStatic<PanacheEntityBase> panacheMock = Mockito.mockStatic(PanacheEntityBase.class);
             MockedStatic<MessageEntity> entityMock = Mockito.mockStatic(MessageEntity.class);
             MockedStatic<MessageProperty> propertyMock = Mockito.mockStatic(MessageProperty.class)) {
            stubCatalog(panacheMock, entityMock, propertyMock);

            String result = Message.format(
                    Message.Type.REQUIRED_ARGUMENT,
                    Message.Entity.PRODUCT,
                    Message.Property.PRICE
            );

            assertEquals("O preço do produto precisa ser informado.", result);
        }
    }

    @Test
    void shouldTreatPropertyNoneAsNullAndFormatExtraArgs() {
        try (MockedStatic<PanacheEntityBase> panacheMock = Mockito.mockStatic(PanacheEntityBase.class);
             MockedStatic<MessageEntity> entityMock = Mockito.mockStatic(MessageEntity.class);
             MockedStatic<MessageProperty> propertyMock = Mockito.mockStatic(MessageProperty.class)) {
            stubCatalog(panacheMock, entityMock, propertyMock);

            String withNone = Message.format(
                    Message.Type.SHOULD_HAVE,
                    Message.Entity.SALE,
                    Message.Property.NONE,
                    "desconto válido"
            );
            String withAmount = Message.format(
                    Message.Type.SHOULD_HAVE,
                    Message.Entity.SALE,
                    Message.Property.AMOUNT,
                    "valor maior que 0"
            );

            assertEquals("A venda precisa ter desconto válido.", withNone);
            assertEquals("A quantidade da venda precisa ter valor maior que 0.", withAmount);
            propertyMock.verify(() -> MessageProperty.getByNameOrThrow(any()), Mockito.times(1));
        }
    }
}
