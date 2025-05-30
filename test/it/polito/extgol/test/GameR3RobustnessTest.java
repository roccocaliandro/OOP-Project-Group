package it.polito.extgol.test;
import static it.polito.extgol.test.TestBranchUtils.assumeBranch;
import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;
import it.polito.extgol.*;

import java.util.*;

public class GameR3RobustnessTest {

    private ExtendedGameOfLife facade;
    private Game game;
    private Board board;

    @Before
    public void setup() {
        facade = new ExtendedGameOfLife();
        game = Game.createExtended("RobustTest", 5, 5);
        board = game.getBoard();
    }

    // 1. BLOOM non deve resuscitare celle 
    @Test
    public void testBloomDoesNotReviveDeadCells() {
        Generation.createInitial(game, board, List.of());
        Game result = facade.run(game, 1, Map.of(0, EventType.BLOOM));
        Generation gen1 = result.getGenerations().get(1);
        assertTrue("BLOOM should not revive dead cells", facade.getAliveCells(gen1).isEmpty());
    }

    // 2. CATACLYSM azzera sempre i lifePoints, anche se erano diversi
    @Test
    public void testCataclysmAlwaysResetsLifePoints() {
        Generation.createInitial(game, board, List.of(new Coord(1,1), new Coord(2,2)));
        board.getTile(new Coord(1,1)).getCell().setLifePoints(7);
        board.getTile(new Coord(2,2)).getCell().setLifePoints(3);
        Game result = facade.run(game, 1, Map.of(0, EventType.CATACLYSM));
        Generation gen1 = result.getGenerations().get(1);
        for (Coord c : List.of(new Coord(1,1), new Coord(2,2))) {
            Cell cell = board.getTile(c).getCell();
            int lp = gen1.getEnergyStates().get(cell);
            assertEquals("After CATACLYSM and death, lifePoints should be -1", -1, lp);
        }
    }

    // 3. FAMINE non deve portare i lifePoints sotto -1
   /*  @Test
    public void testFamineDoesNotGoBelowMinusOne() {
        Generation.createInitial(game, board, List.of(new Coord(1,1)));
        Cell c = board.getTile(new Coord(1,1)).getCell();
        c.setLifePoints(0);
        Game result = facade.run(game, 2, Map.of(0, EventType.FAMINE, 1, EventType.FAMINE));
        Generation gen2 = result.getGenerations().get(2);
        int lp = gen2.getEnergyStates().get(c);
        assertEquals("lifePoints should not go below -1 after repeated FAMINE", -1, lp);
    }*/

    // 4. BLOOM e FAMINE combinati: verifica la somma corretta dei lifePoints
    /*@Test
    public void testBloomAndFamineCombined() {
        
        Generation.createInitial(game, board,
            List.of(new Coord(1,1), new Coord(1,2), new Coord(2,1), new Coord(2,2))
        );
        
        
        Game result = facade.run(game, 2, Map.of(0, EventType.BLOOM, 1, EventType.FAMINE));
        Generation gen1 = result.getGenerations().get(1);
        Generation gen2= result.getGenerations().get(2);

        
        Cell c1 = facade.getAliveCells(gen1).get(new Coord(1,1));
        int lpAfterBloom = gen1.getEnergyStates().get(c1);
        assertEquals("Survival-maintaining conditions give +1, BLOOM  add +2 lifePoints", 3, lpAfterBloom);

        Cell c2 = facade.getAliveCells(gen2).get(new Coord(1,1));
        int lpAfterFamine = gen1.getEnergyStates().get(c2);
        assertEquals("Survival-maintaining conditions give +1, FAMINE remove 1 lifePoints", 3, lpAfterFamine);

       
    }

    */ 

    // 5. SANCTUARY trasforma i VAMPIRE in NAIVE e non tocca gli altri
   /*  @Test
    public void testSanctuaryTurnsVampireToNaiveOnly() {
        Generation.createInitial(game, board, List.of(new Coord(1,1), new Coord(2,2)));
        Cell vampire = board.getTile(new Coord(1,1)).getCell();
        Cell naive = board.getTile(new Coord(2,2)).getCell();
        vampire.setMood(CellMood.VAMPIRE);
        naive.setMood(CellMood.NAIVE);
        Game result = facade.run(game, 1, Map.of(0, EventType.SANCTUARY));
        Generation gen1 = result.getGenerations().get(1);
        assertEquals("Vampire should become Naive after Sanctuary", CellMood.NAIVE, gen1.getMoodStates().get(vampire));
        assertEquals("Naive should remain Naive after Sanctuary", CellMood.NAIVE, gen1.getMoodStates().get(naive));
    }

    // 6. BLOOD MOON: i VAMPIRE convertono i vicini NAIVE/HEALER in VAMPIRE
    @Test
    public void testBloodMoonVampireConversion() {
        Generation.createInitial(game, board, List.of(new Coord(1,1), new Coord(1,2)));
        Cell vampire = board.getTile(new Coord(1,1)).getCell();
        Cell naive = board.getTile(new Coord(1,2)).getCell();
        vampire.setMood(CellMood.VAMPIRE);
        naive.setMood(CellMood.NAIVE);
        Game result = facade.run(game, 1, Map.of(0, EventType.BLOOD_MOON));
        Generation gen1 = result.getGenerations().get(1);
        assertEquals("Naive should become Vampire after Blood Moon", CellMood.VAMPIRE, gen1.getMoodStates().get(naive));
    }
    */
}