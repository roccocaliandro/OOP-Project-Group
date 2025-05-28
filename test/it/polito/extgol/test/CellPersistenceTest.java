package it.polito.extgol.test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.AfterClass;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import org.junit.Before;
import org.junit.Test;

import it.polito.extgol.Board;
import it.polito.extgol.Cell;
import it.polito.extgol.CellMood;
import it.polito.extgol.CellType;
import it.polito.extgol.Coord;
import it.polito.extgol.ExtendedGameOfLife;
import it.polito.extgol.Game;
import it.polito.extgol.Generation;
import it.polito.extgol.Highlander;
import it.polito.extgol.JPAUtil;
import it.polito.extgol.Loner;
import it.polito.extgol.Social;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import static it.polito.extgol.test.TestBranchUtils.assumeBranch;

public class CellPersistenceTest {
    private ExtendedGameOfLife facade;
    private Game game;
    private Board board;

    /**
     * Close JPA after all tests.
     */
    @AfterClass
    public static void closeDB() {
        JPAUtil.close();
    }

    /**
     * Prepare a clean database and new game before each test.
     */
    @Before
    public void setUp() {
        clearDatabase();
        facade = new ExtendedGameOfLife();
        game = Game.createExtended("R1CellTestGame", 5, 5);
        board = game.getBoard();
    }

    private void clearDatabase() {
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        tx.begin();
        for (String table : List.of("generation_state", "generation", "board", "game", "tile")) {
            try {
                em.createNativeQuery("DELETE FROM " + table).executeUpdate();
            } catch (Exception e) {
                System.out.println(table + " does not exist!");
            }
        }
        tx.commit();
        em.close();
    }

    // R1 - Basic Cell Persistence Tests

    @Test
    public void testR1BasicCellPersistence() {
        assumeBranch("R1");
        
        // Create initial generation with basic cells
        Generation.createInitial(game, board, List.of(new Coord(1, 1), new Coord(2, 2)));
        
        facade.saveGame(game);
        
        EntityManager em = JPAUtil.getEntityManager();
        List<Cell> cells = em.createQuery("SELECT c FROM Cell c WHERE c.isAlive = true", Cell.class).getResultList();
        assertEquals("Should have 2 alive cells", 2, cells.size());
        
        // Check that basic cells have default values
        for (Cell cell : cells) {
            assertEquals("Basic cells should have CellType.BASIC", CellType.BASIC, cell.getType());
            assertEquals("Basic cells should start with 0 lifePoints", 0, cell.getLifePoints());
        }
        em.close();
    }

    @Test
    public void testR1LifePointsPersistence() {
        assumeBranch("R1");
        
        Generation.createInitial(game, board, List.of(new Coord(2, 2)));
        
        Cell cell = board.getTile(new Coord(2, 2)).getCell();
        cell.setLifePoints(5);
        
        facade.saveGame(game);
        
        EntityManager em = JPAUtil.getEntityManager();
        Cell persistedCell = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellCoord.x = 2 AND c.cellCoord.y = 2", Cell.class)
            .getSingleResult();
        
        assertEquals("Life points should be persisted correctly", 5, persistedCell.getLifePoints());
        assertTrue("Cell should be alive", persistedCell.isAlive());
        em.close();
    }

    // R1 - Specialized Cell Types Persistence

    @Test
    public void testR1SpecializedCellTypesPersistence() {
        assumeBranch("R1");
        
        Map<Coord, CellType> cellTypesMap = new HashMap<>();
        cellTypesMap.put(new Coord(0, 0), CellType.HIGHLANDER);
        cellTypesMap.put(new Coord(1, 1), CellType.SOCIAL);
        cellTypesMap.put(new Coord(2, 2), CellType.LONER);
        cellTypesMap.put(new Coord(3, 3), CellType.BASIC);
        
        Generation.createInitial(game, board, cellTypesMap);
        facade.saveGame(game);
        
        EntityManager em = JPAUtil.getEntityManager();
        
        // Verify Highlander cell persistence
        List<Cell> highlanders = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellType = :type", Cell.class)
            .setParameter("type", CellType.HIGHLANDER)
            .getResultList();
        assertEquals("Should have one Highlander cell", 1, highlanders.size());
        assertEquals("Highlander should be at (0,0)", new Coord(0, 0), highlanders.get(0).getCoordinates());
        
        // Verify Social cell persistence
        List<Cell> socials = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellType = :type", Cell.class)
            .setParameter("type", CellType.SOCIAL)
            .getResultList();
        assertEquals("Should have one Social cell", 1, socials.size());
        assertEquals("Social should be at (1,1)", new Coord(1, 1), socials.get(0).getCoordinates());
        
        // Verify Loner cell persistence
        List<Cell> loners = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellType = :type", Cell.class)
            .setParameter("type", CellType.LONER)
            .getResultList();
        assertEquals("Should have one Loner cell", 1, loners.size());
        assertEquals("Loner should be at (2,2)", new Coord(2, 2), loners.get(0).getCoordinates());
        
        em.close();
    }

    @Test
    public void testR1SpecializedCellClassesPersistence() {
        assumeBranch("R1");
        
        // Test direct creation and persistence of specialized cell classes
        EntityManager em = JPAUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        tx.begin();
        
        Highlander highlander = new Highlander();
        highlander.setAlive(true);
        highlander.setLifePoints(3);
        
        Social social = new Social();
        social.setAlive(true);
        social.setLifePoints(2);
        
        Loner loner = new Loner();
        loner.setAlive(true);
        loner.setLifePoints(1);
        
        em.persist(highlander);
        em.persist(social);
        em.persist(loner);
        
        tx.commit();
        
        // Verify specialized cells can be queried by their specific classes
        List<Highlander> highlanders = em.createQuery("SELECT h FROM Highlander h", Highlander.class).getResultList();
        assertEquals("Should have 1 Highlander", 1, highlanders.size());
        assertEquals("Highlander should have correct type", CellType.HIGHLANDER, highlanders.get(0).getType());
        assertEquals("Highlander should have correct lifePoints", 3, highlanders.get(0).getLifePoints());
        
        List<Social> socials = em.createQuery("SELECT s FROM Social s", Social.class).getResultList();
        assertEquals("Should have 1 Social", 1, socials.size());
        assertEquals("Social should have correct type", CellType.SOCIAL, socials.get(0).getType());
        
        List<Loner> loners = em.createQuery("SELECT l FROM Loner l", Loner.class).getResultList();
        assertEquals("Should have 1 Loner", 1, loners.size());
        assertEquals("Loner should have correct type", CellType.LONER, loners.get(0).getType());
        
        em.close();
    }

    // R1 - Cell Moods Persistence (Vampires and Healers)

    @Test
    public void testR1CellMoodsPersistence() {
        assumeBranch("R1");
        
        Generation init = Generation.createInitial(game, board, List.of(
            new Coord(1, 1), new Coord(2, 1), new Coord(1, 2)));
        
        // Set different moods
        game.setMoods(CellMood.VAMPIRE, List.of(new Coord(1, 1)));
        game.setMoods(CellMood.HEALER, List.of(new Coord(2, 1)));
        // (1,2) remains NAIVE by default
        
        init.snapCells();
        facade.saveGame(game);
        
        EntityManager em = JPAUtil.getEntityManager();
        
        // Verify vampire cell
        List<Cell> vampires = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellMood = :mood", Cell.class)
            .setParameter("mood", CellMood.VAMPIRE)
            .getResultList();
        assertEquals("Should have one vampire cell", 1, vampires.size());
        assertEquals("Vampire should be at (1,1)", new Coord(1, 1), vampires.get(0).getCoordinates());
        
        // Verify healer cell
        List<Cell> healers = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellMood = :mood", Cell.class)
            .setParameter("mood", CellMood.HEALER)
            .getResultList();
        assertEquals("Should have one healer cell", 1, healers.size());
        assertEquals("Healer should be at (2,1)", new Coord(2, 1), healers.get(0).getCoordinates());
        
        // Verify naive cell
        List<Cell> naives = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellMood = :mood", Cell.class)
            .setParameter("mood", CellMood.NAIVE)
            .getResultList();
        assertEquals("Should have one naive cell", 1, naives.size());
        assertEquals("Naive should be at (1,2)", new Coord(1, 2), naives.get(0).getCoordinates());
        
        em.close();
    }

    @Test
    public void testR1VampireInteractionPersistence() {
        assumeBranch("R1");
        
        // Create stable block with one vampire
        Generation init = Generation.createInitial(game, board, List.of(
            new Coord(1, 1), new Coord(1, 2), new Coord(2, 1), new Coord(2, 2)));
        
        // Set one vampire and give another cell some energy
        game.setMoods(CellMood.VAMPIRE, List.of(new Coord(1, 1)));
        board.getTile(new Coord(2, 1)).getCell().setLifePoints(1);
        init.snapCells();
        
        // Run one evolution to trigger vampire conversion
        Game result = facade.run(game, 1);
        facade.saveGame(result);
        
        EntityManager em = JPAUtil.getEntityManager();
        
        // Check that vampire interactions have been persisted
        List<Cell> vampires = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellMood = :mood", Cell.class)
            .setParameter("mood", CellMood.VAMPIRE)
            .getResultList();
        
        assertTrue("Should have multiple vampire cells after conversion", vampires.size() > 1);
        
        // Verify that the original vampire gained life points
        Cell originalVampire = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellCoord.x = 1 AND c.cellCoord.y = 1", Cell.class)
            .getSingleResult();
        
        assertTrue("Original vampire should have gained life points", 
                   originalVampire.getLifePoints() > 0);
        assertEquals("Original vampire should remain vampire", 
                     CellMood.VAMPIRE, originalVampire.getMood());
        
        em.close();
    }

    @Test
    public void testR1HealerInteractionPersistence() {
        assumeBranch("R1");
        
        // Create two adjacent cells - one healer, one naive
        Generation init = Generation.createInitial(game, board, List.of(
            new Coord(2, 2), new Coord(2, 3), new Coord(3, 2), new Coord(3, 3)));
        
        // Set one as healer
        game.setMoods(CellMood.HEALER, List.of(new Coord(2, 2)));
        init.snapCells();
        
        // Simulate interaction
        Cell healer = board.getTile(new Coord(2, 2)).getCell();
        Cell naive = board.getTile(new Coord(2, 3)).getCell();
        healer.interact(naive);
        
        facade.saveGame(game);
        
        EntityManager em = JPAUtil.getEntityManager();
        
        // Verify healer persisted correctly
        Cell persistedHealer = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellCoord.x = 2 AND c.cellCoord.y = 2", Cell.class)
            .getSingleResult();
        assertEquals("Healer mood should be persisted", CellMood.HEALER, persistedHealer.getMood());
        
        // Verify naive cell received life point
        Cell persistedNaive = em.createQuery(
            "SELECT c FROM Cell c WHERE c.cellCoord.x = 2 AND c.cellCoord.y = 3", Cell.class)
            .getSingleResult();
        assertEquals("Naive should have received 1 life point", 1, persistedNaive.getLifePoints());
        
        em.close();
    }

    // R1 - Evolution and Life Points Persistence

    @Test
    public void testR1CellEvolutionStatePersistence() {
        assumeBranch("R1");
        
        // Create block pattern that survives
        Generation.createInitial(game, board, List.of(
            new Coord(1, 1), new Coord(1, 2), new Coord(2, 1), new Coord(2, 2)));
        
        // Run evolution
        Game result = facade.run(game, 2);
        facade.saveGame(result);
        
        EntityManager em = JPAUtil.getEntityManager();
        
        // Verify we have multiple generations persisted
        List<Generation> generations = em.createQuery(
            "SELECT g FROM Generation g ORDER BY g.step", Generation.class)
            .getResultList();
        assertEquals("Should have 3 generations (0, 1, 2)", 3, generations.size());
        
        // Verify life points evolution was persisted
        for (Generation gen : generations) {
            List<Cell> aliveCells = em.createQuery(
                "SELECT c FROM Cell c WHERE c.isAlive = true", Cell.class)
                .getResultList();
            
            for (Cell cell : aliveCells) {
                // In stable block, cells should gain life points each generation
                assertTrue("Life points should be non-negative", cell.getLifePoints() >= 0);
            }
        }
        
        em.close();
    }

    @Test
    public void testR1SpecializedCellBehaviorPersistence() {
        assumeBranch("R1");
        
        // Test Highlander persistence through lethal conditions
        Map<Coord, CellType> cellTypesMap = new HashMap<>();
        cellTypesMap.put(new Coord(2, 2), CellType.HIGHLANDER);
        
        Generation.createInitial(game, board, cellTypesMap);
        
        // Run several generations to test Highlander's 3-generation survival
        Game result = facade.run(game, 5);
        facade.saveGame(result);
        
        EntityManager em = JPAUtil.getEntityManager();
        
        // Verify Highlander behavior was persisted across generations
        List<Generation> generations = em.createQuery(
            "SELECT g FROM Generation g WHERE g.step <= 3 ORDER BY g.step", Generation.class)
            .getResultList();
        
        // Highlander should survive first 3 generations despite lethal conditions
        for (int i = 0; i < Math.min(3, generations.size()); i++) {
            Cell highlander = em.createQuery(
                "SELECT c FROM Cell c WHERE c.cellType = :type AND c.cellCoord.x = 2 AND c.cellCoord.y = 2", 
                Cell.class)
                .setParameter("type", CellType.HIGHLANDER)
                .getSingleResult();
            
            assertNotNull("Highlander should exist in generation " + i, highlander);
            assertEquals("Should remain Highlander type", CellType.HIGHLANDER, highlander.getType());
        }
        
        em.close();
    }

    @Test
    public void testR1CompleteGameStatePersistence() {
        assumeBranch("R1");
        
        // Create complex scenario with different cell types and moods
        Map<Coord, CellType> cellTypesMap = new HashMap<>();
        cellTypesMap.put(new Coord(1, 1), CellType.HIGHLANDER);
        cellTypesMap.put(new Coord(1, 2), CellType.SOCIAL);
        cellTypesMap.put(new Coord(2, 1), CellType.LONER);
        cellTypesMap.put(new Coord(2, 2), CellType.BASIC);
        
        Generation init = Generation.createInitial(game, board, cellTypesMap);
        
        // Set different moods
        game.setMoods(CellMood.VAMPIRE, List.of(new Coord(1, 1)));
        game.setMoods(CellMood.HEALER, List.of(new Coord(2, 2)));
        init.snapCells();
        
        facade.saveGame(game);
        
        EntityManager em = JPAUtil.getEntityManager();
        
        // Verify complete state persistence
        Long gameId = game.getId();
        Game persistedGame = em.find(Game.class, gameId);
        
        assertNotNull("Game should be persisted", persistedGame);
        assertEquals("Game name should match", "R1CellTestGame", persistedGame.getName());
        
        // Verify board and cells are properly linked
        Board persistedBoard = persistedGame.getBoard();
        assertNotNull("Board should be persisted", persistedBoard);
        
        // Verify all cell types and moods are preserved
        List<Cell> allCells = em.createQuery("SELECT c FROM Cell c", Cell.class).getResultList();
        
        boolean hasHighlander = allCells.stream().anyMatch(c -> c.getType() == CellType.HIGHLANDER);
        boolean hasSocial = allCells.stream().anyMatch(c -> c.getType() == CellType.SOCIAL);
        boolean hasLoner = allCells.stream().anyMatch(c -> c.getType() == CellType.LONER);
        boolean hasVampire = allCells.stream().anyMatch(c -> c.getMood() == CellMood.VAMPIRE);
        boolean hasHealer = allCells.stream().anyMatch(c -> c.getMood() == CellMood.HEALER);
        
        assertTrue("Should have Highlander cell", hasHighlander);
        assertTrue("Should have Social cell", hasSocial);
        assertTrue("Should have Loner cell", hasLoner);
        assertTrue("Should have Vampire cell", hasVampire);
        assertTrue("Should have Healer cell", hasHealer);
        
        em.close();
    }
}
