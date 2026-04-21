package com.alex.andreiev.bn.gridbot.repository;

import com.alex.andreiev.bn.gridbot.DataProvider;
import com.alex.andreiev.bn.gridbot.DbTest;
import modules.ModelDbModule.TradeDb;
import org.junit.jupiter.api.Test;

import static modules.MathUtilsModule.getDecimal;
import static org.junit.jupiter.api.Assertions.*;

class TotalsRepositoryTest extends DbTest {

    @Test
    void findAll() {
        var expectedList = DataProvider.getTotalsDbList();
        expectedList = expectedList.stream().map(t -> totalsRepository.save(t)).toList();
        var actualList = totalsRepository.findAll();
        assertEquals(expectedList.size(), actualList.size());
        assertEquals(expectedList.get(0).getId(), actualList.get(0).getId());
        assertEquals(expectedList.get(1).getId(), actualList.get(1).getId());
    }

    @Test
    void findByBotId() {
        var bot = DataProvider.getGridBotDbList().getFirst();
        bot = gridBotRepository.save(bot);

        var totalList = DataProvider.getTotalsDbList();
        assertTrue(totalList.size() > 1);
        var firstTotal = totalList.getFirst();
        totalsRepository.save(firstTotal);
        var secondTotal = totalList.get(1);
        secondTotal.setBot(bot);
        secondTotal = totalsRepository.save(secondTotal);

        var actualTotal = totalsRepository.findByBotId(secondTotal.getBot().getId());
        assertEquals(secondTotal.getId(), actualTotal.getId());
    }

    @Test
    void delete() {
        var totalsList = DataProvider.getTotalsDbList();
        totalsList = totalsList.stream().map(totalsRepository::save).toList();
        assertFalse(totalsRepository.findAll().isEmpty(), "Db is empty.");
        totalsList.forEach(totalsRepository::delete);
        assertTrue(totalsRepository.findAll().isEmpty(), "Db is not empty after bot removing");
    }

}