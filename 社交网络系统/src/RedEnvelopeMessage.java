import com.oocourse.spec3.main.PersonInterface;
import com.oocourse.spec3.main.RedEnvelopeMessageInterface;
import com.oocourse.spec3.main.TagInterface;

public class RedEnvelopeMessage extends Message implements RedEnvelopeMessageInterface {
    private int money;

    public RedEnvelopeMessage(int messageId, int luckyMoney,
        PersonInterface messagePerson1, PersonInterface messagePerson2) {
        super(messageId, 5 * luckyMoney, messagePerson1, messagePerson2);
        this.money = luckyMoney;
    }

    public RedEnvelopeMessage(int messageId, int luckyMoney,
        PersonInterface messagePerson1, TagInterface messageTag) {
        super(messageId, 5 * luckyMoney, messagePerson1, messageTag);
        this.money = luckyMoney;
    }

    @Override
    public int getMoney() {
        return money;
    }
}
