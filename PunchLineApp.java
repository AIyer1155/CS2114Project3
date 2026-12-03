public class PunchLineApp {
    private static final String USAGE =
        "Usage: java PunchLineApp [lineSize [backOdds frontOdds]]  (size 3-100, odds 0-1, front <= back)";

    public static void main(String[] args) {
        int lineSize = 15;
        double backOdds = RideLine.DEFAULT_BACK_ODDS;
        double frontOdds = RideLine.DEFAULT_FRONT_ODDS;

        if (args.length == 2 || args.length > 3) {
            System.err.println(USAGE);
            System.exit(1);
        }

        RideLine model = null;
        try {
            if (args.length >= 1) {
                lineSize = GameController.parseLineSize(args[0]);
            }
            if (args.length == 3) {
                backOdds = GameController.parseOdds(args[1]);
                frontOdds = GameController.parseOdds(args[2]);
            }
            model = new RideLine(lineSize, "You", new RandomDice(), backOdds, frontOdds);
        } catch (IllegalArgumentException e) {
            System.err.println(e.getMessage());
            System.err.println(USAGE);
            System.exit(1);
        }

        ConsoleView view = new ConsoleView(System.in, System.out);
        GameController controller = new GameController(model, view);

        controller.run();
    }
}
