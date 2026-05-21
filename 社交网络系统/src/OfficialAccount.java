import com.oocourse.spec3.main.OfficialAccountInterface;
import com.oocourse.spec3.main.PersonInterface;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class OfficialAccount implements OfficialAccountInterface {
    private final int ownerId;
    private final int id;
    private final String name;
    private final Map<PersonInterface, Integer> followerContributions; // 关注者与贡献值的映射
    private final Set<Integer> articles; // 存储唯一文章ID

    private int bestContributor = Integer.MIN_VALUE;
    private int bestContribution = Integer.MIN_VALUE;

    public OfficialAccount(int ownerId, int id, String name) {
        this.ownerId = ownerId;
        this.id = id;
        this.name = name;
        this.followerContributions = new HashMap<>();
        this.articles = new HashSet<>();
    }

    @Override
    public int getOwnerId() {
        return ownerId;
    }

    @Override
    public void addFollower(PersonInterface person) {
        followerContributions.put(person, 0);
        int id = person.getId();
        if (0 > bestContribution || (0 == bestContribution && id < bestContributor)) {
            bestContribution = 0;
            bestContributor = id;
        }
    }

    @Override
    public boolean containsFollower(PersonInterface person) {
        return followerContributions.containsKey(person);
    }

    @Override
    public void addArticle(PersonInterface person, int articleId) {
        articles.add(articleId);
        int current = followerContributions.get(person) + 1;
        followerContributions.put(person, current);
        int id = person.getId();
        if (current > bestContribution || (current == bestContribution && id < bestContributor)) {
            bestContribution = current;
            bestContributor = id;
        }
    }

    @Override
    public boolean containsArticle(int articleId) {
        return articles.contains(articleId);
    }

    @Override
    public void removeArticle(int articleId) {
        articles.remove(articleId);
    }

    @Override
    public int getBestContributor() {
        return bestContributor;
    }

    public void reduceContribution(PersonInterface person) {
        int current = followerContributions.get(person) - 1;
        followerContributions.put(person, current);
        if (person.getId() == bestContributor) {
            bestContribution = current;
            for (PersonInterface temp : followerContributions.keySet()) {
                int id = temp.getId();
                if (followerContributions.get(temp) > bestContribution ||
                    (followerContributions.get(temp) == bestContribution && id < bestContributor)) {
                    bestContribution = followerContributions.get(temp);
                    bestContributor = id;
                }
            }
        }
    }

    public Set<PersonInterface> getContributors() {
        return followerContributions.keySet();
    }
}