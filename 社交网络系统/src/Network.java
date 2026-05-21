import com.oocourse.spec3.exceptions.AcquaintanceNotFoundException;
import com.oocourse.spec3.exceptions.ArticleIdNotFoundException;
import com.oocourse.spec3.exceptions.ContributePermissionDeniedException;
import com.oocourse.spec3.exceptions.DeleteArticlePermissionDeniedException;
import com.oocourse.spec3.exceptions.DeleteOfficialAccountPermissionDeniedException;
import com.oocourse.spec3.exceptions.EmojiIdNotFoundException;
import com.oocourse.spec3.exceptions.EqualArticleIdException;
import com.oocourse.spec3.exceptions.EqualEmojiIdException;
import com.oocourse.spec3.exceptions.EqualMessageIdException;
import com.oocourse.spec3.exceptions.EqualOfficialAccountIdException;
import com.oocourse.spec3.exceptions.EqualPersonIdException;
import com.oocourse.spec3.exceptions.EqualRelationException;
import com.oocourse.spec3.exceptions.EqualTagIdException;
import com.oocourse.spec3.exceptions.MessageIdNotFoundException;
import com.oocourse.spec3.exceptions.OfficialAccountIdNotFoundException;
import com.oocourse.spec3.exceptions.PathNotFoundException;
import com.oocourse.spec3.exceptions.PersonIdNotFoundException;
import com.oocourse.spec3.exceptions.RelationNotFoundException;
import com.oocourse.spec3.exceptions.TagIdNotFoundException;
import com.oocourse.spec3.main.EmojiMessageInterface;
import com.oocourse.spec3.main.ForwardMessageInterface;
import com.oocourse.spec3.main.MessageInterface;
import com.oocourse.spec3.main.NetworkInterface;
import com.oocourse.spec3.main.OfficialAccountInterface;
import com.oocourse.spec3.main.PersonInterface;
import com.oocourse.spec3.main.RedEnvelopeMessageInterface;
import com.oocourse.spec3.main.TagInterface;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;

public class Network implements NetworkInterface {
    private final Map<Integer, PersonInterface> persons = new HashMap<>();
    private final Map<Integer, OfficialAccountInterface> accounts = new HashMap<>();
    private final Set<Integer> articles = new HashSet<>();
    private final Map<Integer, Integer> articleContributors = new HashMap<>();
    private final Map<Integer, MessageInterface> messages = new HashMap<>();
    private final Map<Integer, Integer> emojiIdtoHeat = new HashMap<>();

    private final UnionFind unionFind = new UnionFind();
    private boolean isUnionFindDirty = false;
    private final Map<Integer, Set<Integer>> adjacency = new HashMap<>();

    private int tripleSum = 0;

    private void rebuildUnionFind() {
        unionFind.getParent().clear();
        unionFind.getRank().clear();
        // 初始化父节点和秩
        for (Integer id : persons.keySet()) {
            unionFind.addPerson(id);
        }
        // 使用BFS构建连通分量
        Set<Integer> visited = new HashSet<>();
        for (Integer id : persons.keySet()) {
            if (!visited.contains(id)) {
                Queue<Integer> queue = new LinkedList<>();
                queue.add(id);
                visited.add(id);
                int root = id;
                while (!queue.isEmpty()) {
                    int u = queue.poll();
                    unionFind.getParent().put(u, root);
                    for (int v : adjacency.get(u)) {
                        if (!visited.contains(v)) {
                            visited.add(v);
                            queue.add(v);
                            unionFind.getParent().put(v, root);
                        }
                    }
                }
            }
        }
        isUnionFindDirty = false;
    }

    @Override
    public boolean containsPerson(int id) {
        return persons.containsKey(id);
    }

    @Override
    public PersonInterface getPerson(int id) {
        return persons.get(id);
    }

    @Override
    public void addPerson(PersonInterface person) throws EqualPersonIdException {
        int id = person.getId();
        if (containsPerson(id)) {
            throw new EqualPersonIdException(id);
        }
        persons.put(id, person);
        unionFind.addPerson(id);
        adjacency.put(id, new HashSet<>());
    }

    @Override
    public void addRelation(int id1, int id2, int value) throws
        PersonIdNotFoundException, EqualRelationException {
        if (!containsPerson(id1) || !containsPerson(id2)) {
            throw new PersonIdNotFoundException(containsPerson(id1) ? id2 : id1);
        }
        PersonInterface person1 = getPerson(id1);
        PersonInterface person2 = getPerson(id2);
        if (person1.isLinked(person2)) {
            throw new EqualRelationException(id1, id2);
        }
        addTripleSum(id1, id2);
        ((Person) person1).addAcquaintance(person2, value);
        ((Person) person2).addAcquaintance(person1, value);
        unionFind.union(id1, id2);
        adjacency.get(id1).add(id2);
        adjacency.get(id2).add(id1);
    }

    @Override
    public void modifyRelation(int id1, int id2, int value) throws
        PersonIdNotFoundException, EqualPersonIdException, RelationNotFoundException {
        if (!containsPerson(id1) || !containsPerson(id2)) {
            throw new PersonIdNotFoundException(containsPerson(id1) ? id2 : id1);
        }
        if (id1 == id2) {
            throw new EqualPersonIdException(id1);
        }
        PersonInterface person1 = getPerson(id1);
        PersonInterface person2 = getPerson(id2);
        if (!person1.isLinked(person2)) {
            throw new RelationNotFoundException(id1, id2);
        }
        int oldValue = person1.queryValue(person2);
        int newValue = oldValue + value;
        if (newValue > 0) {
            ((Person) person1).addAcquaintance(person2, newValue);
            ((Person) person2).addAcquaintance(person1, newValue);
        } else {
            ((Person) person1).removeAcquaintance(person2);
            ((Person) person2).removeAcquaintance(person1);
            isUnionFindDirty = true; // 重置脏标记
            adjacency.get(id1).remove(id2);
            adjacency.get(id2).remove(id1);
            delTripleSum(id1, id2);
            for (TagInterface tag : ((Person) person1).getTags().values()) {
                if (tag.hasPerson(person2)) {
                    tag.delPerson(person2);
                }
            }
            for (TagInterface tag : ((Person) person2).getTags().values()) {
                if (tag.hasPerson(person1)) {
                    tag.delPerson(person1);
                }
            }
        }
    }

    @Override
    public int queryValue(int id1, int id2) throws
        PersonIdNotFoundException, RelationNotFoundException {
        if (!containsPerson(id1) || !containsPerson(id2)) {
            throw new PersonIdNotFoundException(containsPerson(id1) ? id2 : id1);
        }
        PersonInterface person1 = getPerson(id1);
        PersonInterface person2 = getPerson(id2);
        if (!person1.isLinked(person2)) {
            throw new RelationNotFoundException(id1, id2);
        }
        return person1.queryValue(person2);
    }

    @Override
    public boolean isCircle(int id1, int id2) throws PersonIdNotFoundException {
        if (!containsPerson(id1) || !containsPerson(id2)) {
            throw new PersonIdNotFoundException(containsPerson(id1) ? id2 : id1);
        }
        if (isUnionFindDirty) {
            rebuildUnionFind();
        }
        return unionFind.isConnect(id1, id2);
    }

    @Override
    public int queryTripleSum() {
        return tripleSum;
    }

    private void addTripleSum(int id1, int id2) {
        PersonInterface p2 = getPerson(id2);
        for (Integer id: adjacency.get(id1)) {
            if (getPerson(id).isLinked(p2)) {
                tripleSum++;
            }
        }
    }

    private void delTripleSum(int id1, int id2) {
        PersonInterface p2 = getPerson(id2);
        for (Integer id: adjacency.get(id1)) {
            if (getPerson(id).isLinked(p2)) {
                tripleSum--;
            }
        }
    }

    @Override
    public void addTag(int personId, TagInterface tag) throws
        PersonIdNotFoundException, EqualTagIdException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        PersonInterface person = getPerson(personId);
        if (person.containsTag(tag.getId())) {
            throw new EqualTagIdException(tag.getId());
        }
        person.addTag(tag);
    }

    @Override
    public void addPersonToTag(int personId1, int personId2, int tagId) throws
        PersonIdNotFoundException, RelationNotFoundException,
        TagIdNotFoundException, EqualPersonIdException {
        if (!containsPerson(personId1) || !containsPerson(personId2)) {
            throw new PersonIdNotFoundException(containsPerson(personId1) ? personId2 : personId1);
        }
        if (personId1 == personId2) {
            throw new EqualPersonIdException(personId1);
        }
        PersonInterface person1 = getPerson(personId1);
        PersonInterface person2 = getPerson(personId2);
        if (!person2.isLinked(person1)) {
            throw new RelationNotFoundException(personId1, personId2);
        }
        if (!person2.containsTag(tagId)) {
            throw new TagIdNotFoundException(tagId);
        }
        TagInterface tag = person2.getTag(tagId);
        if (tag.hasPerson(person1)) {
            throw new EqualPersonIdException(personId1);
        }
        if (tag.getSize() > 999) {
            return; // 不做操作
        }
        tag.addPerson(person1);
    }

    @Override
    public int queryTagValueSum(int personId, int tagId) throws PersonIdNotFoundException,
        TagIdNotFoundException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        PersonInterface person = getPerson(personId);
        if (!person.containsTag(tagId)) {
            throw new TagIdNotFoundException(tagId);
        }
        return getPerson(personId).getTag(tagId).getValueSum();
    }

    @Override
    public int queryTagAgeVar(int personId, int tagId) throws
        PersonIdNotFoundException, TagIdNotFoundException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        PersonInterface person = getPerson(personId);
        if (!person.containsTag(tagId)) {
            throw new TagIdNotFoundException(tagId);
        }
        TagInterface tag = person.getTag(tagId);
        return tag.getAgeVar();
    }

    @Override
    public void delPersonFromTag(int personId1, int personId2, int tagId) throws
        PersonIdNotFoundException, TagIdNotFoundException {
        if (!containsPerson(personId1) || !containsPerson(personId2)) {
            throw new PersonIdNotFoundException(containsPerson(personId1) ? personId2 : personId1);
        }
        PersonInterface person1 = getPerson(personId1);
        PersonInterface person2 = getPerson(personId2);
        if (!person2.containsTag(tagId)) {
            throw new TagIdNotFoundException(tagId);
        }
        TagInterface tag = person2.getTag(tagId);
        if (!tag.hasPerson(person1)) {
            throw new PersonIdNotFoundException(personId1);
        }
        tag.delPerson(person1);
    }

    @Override
    public void delTag(int personId, int tagId) throws PersonIdNotFoundException,
        TagIdNotFoundException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        PersonInterface person = getPerson(personId);
        if (!person.containsTag(tagId)) {
            throw new TagIdNotFoundException(tagId);
        }
        person.delTag(tagId);
    }

    @Override
    public boolean containsMessage(int id) {
        return messages.containsKey(id);
    }

    @Override
    public void addMessage(MessageInterface message) throws EqualMessageIdException,
        EmojiIdNotFoundException, EqualPersonIdException, ArticleIdNotFoundException {
        if (containsMessage(message.getId())) {
            throw new EqualMessageIdException(message.getId());
        }
        if (message instanceof EmojiMessageInterface) {
            int emojiId = ((EmojiMessageInterface) message).getEmojiId();
            if (!containsEmojiId(emojiId)) {
                throw new EmojiIdNotFoundException(emojiId);
            }
        }
        if (message instanceof ForwardMessageInterface) {
            int articleId =  ((ForwardMessageInterface) message).getArticleId();
            if (!containsArticle(articleId)) {
                throw new ArticleIdNotFoundException(articleId);
            }
            if (!((Person) message.getPerson1()).containsArticle(articleId)) {
                throw new ArticleIdNotFoundException(articleId);
            }
        }
        if (message.getType() == 0 && message.getPerson1().equals(message.getPerson2())) {
            throw new EqualPersonIdException(message.getPerson1().getId());
        }
        messages.put(message.getId(), message);
    }

    @Override
    public MessageInterface getMessage(int id) {
        return messages.get(id);
    }

    @Override
    public void sendMessage(int id) throws
        RelationNotFoundException, MessageIdNotFoundException, TagIdNotFoundException {
        MessageInterface message = getMessage(id);
        if (message == null) {
            throw new MessageIdNotFoundException(id);
        }
        if (message.getType() == 0) {
            handlePrivateMessage(message);
        } else if (message.getType() == 1) {
            handleGroupMessage(message);
        }
        if (message instanceof EmojiMessageInterface) {
            int emojiId = ((EmojiMessageInterface) message).getEmojiId();
            emojiIdtoHeat.put(emojiId, emojiIdtoHeat.get(emojiId) + 1);
        }
    }

    private void handlePrivateMessage(MessageInterface message) throws RelationNotFoundException {
        PersonInterface p1 = message.getPerson1();
        PersonInterface p2 = message.getPerson2();
        if (!p1.isLinked(p2)) {
            throw new RelationNotFoundException(p1.getId(), p2.getId());
        }
        int socialValue = message.getSocialValue();
        p1.addSocialValue(socialValue);
        p2.addSocialValue(socialValue);
        if (message instanceof RedEnvelopeMessageInterface) {
            int amount = ((RedEnvelopeMessageInterface) message).getMoney();
            p1.addMoney(-amount);
            p2.addMoney(amount);
        }
        if (message instanceof ForwardMessageInterface) {
            int articleId = ((ForwardMessageInterface) message).getArticleId();
            ((Person) p2).addArticle(articleId);
        }
        ((Person) p2).addMessage(message);
        messages.remove(message.getId());
    }

    private void handleGroupMessage(MessageInterface message) throws TagIdNotFoundException {
        PersonInterface sender = message.getPerson1();
        TagInterface tag = message.getTag();
        if (!sender.containsTag(tag.getId())) {
            throw new TagIdNotFoundException(tag.getId());
        }
        int socialValue = message.getSocialValue();
        sender.addSocialValue(socialValue);
        Set<PersonInterface> persons = ((Tag) tag).getPersons();
        for (PersonInterface person : persons) {
            person.addSocialValue(socialValue);
            if (message instanceof RedEnvelopeMessageInterface) {
                int total = ((RedEnvelopeMessageInterface) message).getMoney();
                int perPerson = total / persons.size();
                sender.addMoney(-perPerson);
                person.addMoney(perPerson);
            }
            if (message instanceof ForwardMessageInterface) {
                int articleId = ((ForwardMessageInterface) message).getArticleId();
                ((Person) person).addArticle(articleId);
            }
            ((Person) person).addMessage(message);
        }
        messages.remove(message.getId());
    }

    @Override
    public int querySocialValue(int id) throws PersonIdNotFoundException {
        if (!containsPerson(id)) {
            throw new PersonIdNotFoundException(id);
        }
        return getPerson(id).getSocialValue();
    }

    @Override
    public List<MessageInterface> queryReceivedMessages(int id) throws PersonIdNotFoundException {
        if (!containsPerson(id)) {
            throw new PersonIdNotFoundException(id);
        }
        return getPerson(id).getReceivedMessages();
    }

    @Override
    public boolean containsEmojiId(int id) {
        return emojiIdtoHeat.containsKey(id);
    }

    @Override
    public void storeEmojiId(int id) throws EqualEmojiIdException {
        if (containsEmojiId(id)) {
            throw new EqualEmojiIdException(id);
        }
        emojiIdtoHeat.put(id, 0);
    }

    @Override
    public int queryMoney(int id) throws PersonIdNotFoundException {
        if (!containsPerson(id)) {
            throw new PersonIdNotFoundException(id);
        }
        return getPerson(id).getMoney();
    }

    @Override
    public int queryPopularity(int id) throws EmojiIdNotFoundException {
        if (!containsEmojiId(id)) {
            throw new EmojiIdNotFoundException(id);
        }
        return emojiIdtoHeat.get(id);
    }

    @Override
    public int deleteColdEmoji(int limit) {
        emojiIdtoHeat.entrySet().removeIf(entry -> entry.getValue() < limit);
        messages.entrySet().removeIf(entry -> {
            if (entry.getValue() instanceof EmojiMessageInterface) {
                int emojiId = ((EmojiMessageInterface) entry.getValue()).getEmojiId();
                return !emojiIdtoHeat.containsKey(emojiId);
            }
            return false;
        });
        return emojiIdtoHeat.size();
    }

    @Override
    public int queryBestAcquaintance(int id) throws
        PersonIdNotFoundException, AcquaintanceNotFoundException {
        if (!containsPerson(id)) {
            throw new PersonIdNotFoundException(id);
        }
        PersonInterface person = getPerson(id);
        Map<Integer, PersonInterface> acquaintances = ((Person) person).getAcquaintances();
        if (acquaintances.isEmpty()) {
            throw new AcquaintanceNotFoundException(id);
        }
        return ((Person) person).getBestAcquaintance();
    }

    @Override
    public int queryCoupleSum() {
        Map<Integer, Integer> bestAcquaintanceMap =  new HashMap<>();
        for (int id : adjacency.keySet()) {
            try {
                if (!adjacency.get(id).isEmpty()) {
                    int best = queryBestAcquaintance(id);
                    bestAcquaintanceMap.put(id, best);
                }
            } catch (PersonIdNotFoundException | AcquaintanceNotFoundException e) {
                throw new RuntimeException(e);
            }
        }
        int count = 0;
        Set<Integer> isVisited = new HashSet<>();
        for (int id1 : bestAcquaintanceMap.keySet()) {
            if (!isVisited.contains(id1)) {
                int best1 = bestAcquaintanceMap.get(id1);
                if (bestAcquaintanceMap.get(best1) == id1) {
                    isVisited.add(best1);
                    isVisited.add(id1);
                    count++;
                }
            }
        }
        return count;
    }

    @Override
    public int queryShortestPath(int id1,int id2) throws PersonIdNotFoundException,
        PathNotFoundException {
        if (!containsPerson(id1) || !containsPerson(id2)) {
            throw new PersonIdNotFoundException(containsPerson(id1) ? id2 : id1);
        }
        if (id1 == id2) {
            return 0;
        }
        Map<Integer, Integer> distance = new HashMap<>();
        Queue<Integer> queue = new LinkedList<>();
        distance.put(id1, 0);
        queue.add(id1);
        while (!queue.isEmpty()) {
            int current = queue.poll();
            for (int neighbor : adjacency.get(current)) {
                if (!distance.containsKey(neighbor)) {
                    distance.put(neighbor, distance.get(current) + 1);
                    if (neighbor == id2) {
                        return distance.get(neighbor);
                    }
                    queue.add(neighbor);
                }
            }
        }
        throw new PathNotFoundException(id1, id2);
    }

    @Override
    public boolean containsAccount(int id) {
        return accounts.containsKey(id);
    }

    @Override
    public void createOfficialAccount(int personId, int accountId, String name) throws
        PersonIdNotFoundException, EqualOfficialAccountIdException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        if (accounts.containsKey(accountId)) {
            throw new EqualOfficialAccountIdException(accountId);
        }
        OfficialAccountInterface officialAccount = new OfficialAccount(personId, accountId, name);
        officialAccount.addFollower(getPerson(personId));
        accounts.put(accountId, officialAccount);
    }

    @Override
    public void deleteOfficialAccount(int personId, int accountId) throws
        PersonIdNotFoundException, OfficialAccountIdNotFoundException,
        DeleteOfficialAccountPermissionDeniedException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        if (!accounts.containsKey(accountId)) {
            throw new OfficialAccountIdNotFoundException(accountId);
        }
        OfficialAccountInterface officialAccount = accounts.get(accountId);
        if (officialAccount.getOwnerId() != personId) {
            throw new DeleteOfficialAccountPermissionDeniedException(personId, accountId);
        }
        accounts.remove(accountId);
    }

    @Override
    public boolean containsArticle(int id) {
        return articles.contains(id);
    }

    @Override
    public void contributeArticle(int personId,int accountId,int articleId) throws
        PersonIdNotFoundException, OfficialAccountIdNotFoundException,
        EqualArticleIdException, ContributePermissionDeniedException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        if (!accounts.containsKey(accountId)) {
            throw new OfficialAccountIdNotFoundException(accountId);
        }
        if (containsArticle(articleId)) {
            throw new EqualArticleIdException(articleId);
        }
        OfficialAccountInterface officialAccount = accounts.get(accountId);
        if (!officialAccount.containsFollower(getPerson(personId))) {
            throw new ContributePermissionDeniedException(personId, articleId);
        }
        articles.add(articleId);
        articleContributors.put(articleId, personId);
        officialAccount.addArticle(getPerson(personId), articleId);
        for (PersonInterface person : ((OfficialAccount) officialAccount).getContributors()) {
            ((Person) person).addArticle(articleId);
        }
    }

    @Override
    public void deleteArticle(int personId,int accountId,int articleId) throws
        PersonIdNotFoundException, OfficialAccountIdNotFoundException,
        ArticleIdNotFoundException, DeleteArticlePermissionDeniedException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        if (!accounts.containsKey(accountId)) {
            throw new OfficialAccountIdNotFoundException(accountId);
        }
        OfficialAccountInterface officialAccount = accounts.get(accountId);
        if (!officialAccount.containsArticle(articleId)) {
            throw new ArticleIdNotFoundException(articleId);
        }
        if (officialAccount.getOwnerId() != personId) {
            throw new DeleteArticlePermissionDeniedException(personId, articleId);
        }
        int contributorId = articleContributors.get(articleId);
        officialAccount.removeArticle(articleId);
        ((OfficialAccount) officialAccount).reduceContribution(getPerson(contributorId));
        for (PersonInterface person : ((OfficialAccount) officialAccount).getContributors()) {
            ((Person) person).removeArticle(articleId);
        }
    }

    @Override
    public void followOfficialAccount(int personId,int accountId) throws
        PersonIdNotFoundException, OfficialAccountIdNotFoundException, EqualPersonIdException {
        if (!containsPerson(personId)) {
            throw new PersonIdNotFoundException(personId);
        }
        if (!accounts.containsKey(accountId)) {
            throw new OfficialAccountIdNotFoundException(accountId);
        }
        OfficialAccountInterface officialAccount = accounts.get(accountId);
        if (officialAccount.containsFollower(getPerson(personId))) {
            throw new EqualPersonIdException(personId);
        }
        officialAccount.addFollower(getPerson(personId));
    }

    @Override
    public int queryBestContributor(int id) throws OfficialAccountIdNotFoundException {
        if (!accounts.containsKey(id)) {
            throw new OfficialAccountIdNotFoundException(id);
        }
        return accounts.get(id).getBestContributor();
    }

    @Override
    public List<Integer> queryReceivedArticles(int id) throws PersonIdNotFoundException {
        if (!containsPerson(id)) {
            throw new PersonIdNotFoundException(id);
        }
        return getPerson(id).queryReceivedArticles();
    }

    public MessageInterface[] getMessages() { return null; }

}