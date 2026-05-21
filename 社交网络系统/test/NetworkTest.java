import com.oocourse.spec3.exceptions.*;
import org.junit.Before;
import org.junit.Test;

import java.util.Random;

import static org.junit.Assert.*;

public class NetworkTest {
    private Network network;

    @Before
    public void setUp() throws Exception {
        network = new Network();

        network.addPerson(new Person(1, "p1", 1));
        network.addPerson(new Person(2, "p2", 2));
        network.addPerson(new Person(3, "p3", 3));

        network.addRelation(1, 2, 100);
        network.addRelation(1, 3, 100);
        network.addTag(1, new Tag(1));
        network.addPersonToTag(2, 1, 1);
        network.addPersonToTag(3, 1, 1);
    }

    @Test
    public void testDeleteColdEmoji_AllBelowLimit() throws EqualEmojiIdException, EqualMessageIdException, EmojiIdNotFoundException, RelationNotFoundException, TagIdNotFoundException, EqualPersonIdException, MessageIdNotFoundException, ArticleIdNotFoundException {
        // 添加三个emoji
        network.storeEmojiId(101);
        network.storeEmojiId(102);
        network.storeEmojiId(103);

        // 发送消息增加热度
        addEmojiMessage(101, 1, 1, 1); // 热度+1
        addEmojiMessage(102, 2, 2, 2); // 热度+2
        addEmojiMessage(103, 3, 3, 3); // 热度+3

        // 删除热度<4的emoji
        int remaining = network.deleteColdEmoji(4);
        assertEquals(0, remaining);
        assertFalse(network.containsEmojiId(101));
        assertFalse(network.containsEmojiId(102));
        assertFalse(network.containsEmojiId(103));
        assertEquals(0, network.getMessages().length); // 所有相关消息应被删除
    }

    @Test
    public void testDeleteColdEmoji_PartialDeletion() throws EqualEmojiIdException, EqualMessageIdException, EmojiIdNotFoundException, RelationNotFoundException, TagIdNotFoundException, EqualPersonIdException, MessageIdNotFoundException, ArticleIdNotFoundException {
        network.storeEmojiId(201);
        network.storeEmojiId(202);

        addEmojiMessage(201, 5, 5, 1); // 热度5
        addEmojiMessage( 202, 3, 3, 2); // 热度3

        int remaining = network.deleteColdEmoji(4);
        assertEquals(1, remaining);
        assertTrue(network.containsEmojiId(201));
        assertFalse(network.containsEmojiId(202));
        assertEquals(5, network.getMessages().length); // 只保留201的消息
    }

    @Test
    public void testDeleteColdEmoji_MixedMessageTypes() throws EqualEmojiIdException, EqualMessageIdException, EmojiIdNotFoundException, EqualPersonIdException, ArticleIdNotFoundException, RelationNotFoundException, TagIdNotFoundException, MessageIdNotFoundException {
        network.storeEmojiId(301);
        addEmojiMessage(301, 2, 2, 1); // 热度2

        // 添加非Emoji消息
        Message normalMsg = new Message(999, 0, network.getPerson(1), network.getPerson(2));
        network.addMessage(normalMsg);

        network.deleteColdEmoji(3);
        assertFalse(network.containsEmojiId(301));
        assertEquals(1, network.getMessages().length);
        assertTrue(network.containsMessage(999)); // 普通消息应保留
    }

    @Test
    public void testDeleteColdEmoji_NoEmoji() {
        int remaining = network.deleteColdEmoji(0);
        assertEquals(0, remaining);
    }

    @Test
    public void testDeleteColdEmoji_ZeroLimit() throws EqualEmojiIdException, EqualMessageIdException, EmojiIdNotFoundException, RelationNotFoundException, TagIdNotFoundException, EqualPersonIdException, MessageIdNotFoundException, ArticleIdNotFoundException {
        network.storeEmojiId(401);
        addEmojiMessage( 401, 0, 0, 1); // 热度1

        int remaining = network.deleteColdEmoji(0);
        assertEquals(1, remaining); // 0 >= 0，不删除
        assertTrue(network.containsEmojiId(401));
        assertEquals(0, network.getMessages().length);
    }

    @Test
    public void testDeleteColdEmoji_MinusLimit() throws EqualEmojiIdException, EqualMessageIdException, EmojiIdNotFoundException, RelationNotFoundException, TagIdNotFoundException, EqualPersonIdException, MessageIdNotFoundException, ArticleIdNotFoundException {
        network.storeEmojiId(501);
        addEmojiMessage( 501, 0, 0, 1); // 热度0

        int remaining = network.deleteColdEmoji(-1);
        assertEquals(1, remaining); // 0 >= -1，不删除
        assertTrue(network.containsEmojiId(501));
        assertEquals(0, network.getMessages().length);
    }

    private void addEmojiMessage(int emojiId, int times, int other, int order) throws EqualMessageIdException, EmojiIdNotFoundException, EqualPersonIdException, ArticleIdNotFoundException, RelationNotFoundException, TagIdNotFoundException, MessageIdNotFoundException {
        for (int i = 0; i < times + other; i++) {
            Random random = new Random();
            int probability = 50; // 50%的概率

            if (random.nextInt(100) < probability) {
                int personId2 = random.nextInt(2) + 2;
                EmojiMessage msg = new EmojiMessage(i + 1000 + 100 * (order - 1), emojiId, network.getPerson(1), network.getPerson(personId2));
                network.addMessage(msg);
                if (i < times) {
                    network.sendMessage(msg.getId());
                }
            } else {
                EmojiMessage msg = new EmojiMessage(i + 1000 + 100 * (order - 1), emojiId, network.getPerson(1), network.getPerson(1).getTag(1));
                network.addMessage(msg);
                if (i < times) {
                    network.sendMessage(msg.getId());
                }
            }
        }
    }

}