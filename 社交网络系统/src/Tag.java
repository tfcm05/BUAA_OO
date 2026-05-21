import com.oocourse.spec3.main.PersonInterface;
import com.oocourse.spec3.main.TagInterface;

import java.util.HashSet;
import java.util.Set;

public class Tag implements TagInterface {
    private final int id;
    private final Set<PersonInterface> persons;

    public Tag(int id) {
        this.id = id;
        this.persons = new HashSet<>();
    }

    @Override
    public int getId() {
        return id;
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof TagInterface) {
            return ((TagInterface) obj).getId() == id;
        }
        return false;
    }

    @Override
    public void addPerson(PersonInterface person) {
        persons.add(person);
    }

    @Override
    public boolean hasPerson(PersonInterface person) {
        return persons.contains(person);
    }

    @Override
    public int getValueSum() {
        int sum = 0;
        for (PersonInterface p1 : persons) {
            for (PersonInterface p2 : ((Person) p1).getAcquaintances().values()) {
                if (persons.contains(p2) && p1.getId() < p2.getId()) {
                    sum += 2 * p1.queryValue(p2);
                }
            }
        }
        return sum;
    }

    @Override
    public int getAgeMean() {
        if (persons.isEmpty()) {
            return 0;
        }
        int sum = persons.stream().mapToInt(PersonInterface::getAge).sum();
        return sum / persons.size();
    }

    @Override
    public int getAgeVar() {
        if (persons.isEmpty()) {
            return 0;
        }
        int mean = getAgeMean();
        int sum = persons.stream().mapToInt(p -> (p.getAge() - mean) * (p.getAge() - mean)).sum();
        return sum / persons.size();
    }

    @Override
    public void delPerson(PersonInterface person) {
        persons.remove(person);
    }

    @Override
    public int getSize() {
        return persons.size();
    }

    public Set<PersonInterface> getPersons() {
        return persons;
    }
}