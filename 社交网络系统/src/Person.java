import com.oocourse.spec3.main.MessageInterface;
import com.oocourse.spec3.main.PersonInterface;
import com.oocourse.spec3.main.TagInterface;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Person implements PersonInterface {
    private final int id;
    private final String name;
    private final int age;
    private final Map<Integer, PersonInterface> acquaintances = new HashMap<>();
    private final Map<Integer, Integer> values = new HashMap<>();
    private final Map<Integer, TagInterface> tags = new HashMap<>();
    private final MyLinkedList<Integer> receivedArticles = new MyLinkedList<>();
    private int money = 0;
    private int socialValue = 0;
    private final MyLinkedList<MessageInterface> messages = new MyLinkedList<>();

    private int bestAcquaintanceId = Integer.MIN_VALUE;
    private int bestValue = Integer.MIN_VALUE;

    public Person(int id, String name, int age) {
        this.id = id;
        this.name = name;
        this.age = age;
    }

    @Override
    public int getId() { return id; }

    @Override
    public String getName() { return name; }

    @Override
    public int getAge() { return age; }

    @Override
    public boolean containsTag(int tagId) {
        return tags.containsKey(tagId);
    }

    @Override
    public TagInterface getTag(int tagId) {
        return tags.getOrDefault(tagId, null);
    }

    @Override
    public void addTag(TagInterface tag) {
        int tagId = tag.getId();
        if (tags.containsKey(tagId)) {
            return;
        }
        tags.put(tagId, tag);
    }

    @Override
    public void delTag(int tagId) {
        tags.remove(tagId);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof PersonInterface && ((PersonInterface) obj).getId() == id;
    }

    @Override
    public boolean isLinked(PersonInterface person) {
        int personId = person.getId();
        return acquaintances.containsKey(personId) || id == personId;
    }

    @Override
    public int queryValue(PersonInterface person) {
        int personId = person.getId();
        return values.getOrDefault(personId, 0);
    }

    public int getBestAcquaintance() {
        return  bestAcquaintanceId;
    }

    public void addAcquaintance(PersonInterface person, int value) {
        int personId = person.getId();
        acquaintances.put(personId, person);
        values.put(personId, value);

        if (personId == bestAcquaintanceId &&  value < bestValue) {
            findBestAcquaintance();
        }

        if (value > bestValue || (value == bestValue && person.getId() < bestAcquaintanceId)) {
            bestValue = value;
            bestAcquaintanceId = person.getId();
        }
    }

    public void removeAcquaintance(PersonInterface person) {
        int personId = person.getId();
        acquaintances.remove(personId);
        values.remove(personId);

        if (personId == bestAcquaintanceId) {
            findBestAcquaintance();
        }
    }

    private void findBestAcquaintance() {
        bestValue = Integer.MIN_VALUE;
        bestAcquaintanceId = Integer.MIN_VALUE;
        for (Map.Entry<Integer, Integer> entry : values.entrySet()) {
            int currentId = entry.getKey();
            int currentValue = entry.getValue();
            if (currentValue > bestValue ||
                (currentValue == bestValue && currentId < bestAcquaintanceId)) {
                bestValue = currentValue;
                bestAcquaintanceId = currentId;
            }
        }
    }

    public Map<Integer, PersonInterface> getAcquaintances() {
        return acquaintances;
    }

    public Map<Integer, TagInterface> getTags() {
        return tags;
    }

    @Override
    public List<Integer> getReceivedArticles() {
        return receivedArticles.toList();
    }

    public void addArticle(int articleId) {
        receivedArticles.add(0, articleId);
    }

    public void removeArticle(int articleId) {
        receivedArticles.remove(articleId);
    }

    public boolean containsArticle(int articleId) {
        return receivedArticles.contains(articleId);
    }

    @Override
    public List<Integer> queryReceivedArticles() {
        return receivedArticles.queryList();
    }

    @Override
    public void addSocialValue(int num) {
        socialValue += num;
    }

    @Override
    public int getSocialValue() {
        return socialValue;
    }

    @Override
    public List<MessageInterface> getMessages() {
        return messages.toList();
    }

    public void addMessage(MessageInterface message) {
        messages.add(0, message);
    }

    @Override
    public List<MessageInterface> getReceivedMessages() {
        return messages.queryList();
    }

    @Override
    public void addMoney(int num) {
        money += num;
    }

    @Override
    public int getMoney() {
        return money;
    }

    public boolean strictEquals(PersonInterface person) { return true; }
}