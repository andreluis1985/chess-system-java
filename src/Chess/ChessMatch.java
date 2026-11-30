
package Chess;

import java.security.InvalidParameterException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import BoardGame.Board;
import BoardGame.Piece;
import BoardGame.Position;
import Chess.Pieces.Bishop;
import Chess.Pieces.King;
import Chess.Pieces.Knight;
import Chess.Pieces.Pawn;
import Chess.Pieces.Queen;
import Chess.Pieces.Rook;

public class ChessMatch {

    private int turn;
    private Color currentPlayer;
    private Board board;
    private boolean check;
    private boolean checkmate;
    private ChessPiece promoted;

    private ChessPiece enPassantVulnerable;
    private Position enPassantCapturePosition;

    private List<Piece> piecesOnTheBoard = new ArrayList<>();
    private List<Piece> capturedPieces = new ArrayList<>();

    public ChessMatch() {
        board = new Board(8, 8);
        turn = 1;
        currentPlayer = Color.WHITE;
        check = false;
        checkmate = false;
        initialSetup();
    }

    public int getTurn() {
        return turn;
    }

    public Color getCurrentPlayer() {
        return currentPlayer;
    }

    public boolean getCheck() {
        return check;
    }

    public boolean getCheckMate() {
        return checkmate;
    }

    public ChessPiece getEnPassantVulnerable() {
        return enPassantVulnerable;
    }
    
    public ChessPiece getpromoted() {
    	return promoted;
    }

    public ChessPiece[][] getPieces() {

        ChessPiece[][] mat = new ChessPiece[board.getRows()][board.getColumns()];

        for (int i = 0; i < board.getRows(); i++) {
            for (int j = 0; j < board.getColumns(); j++) {
                mat[i][j] = (ChessPiece) board.piece(i, j);
            }
        }

        return mat;
    }

    public boolean[][] possibleMoves(ChessPosition sourcePosition) {

        Position position = sourcePosition.toPosition();

        validateSourcePosition(position);

        return board.piece(position).possibleMoves();
    }

    public ChessPiece performChessMove(
            ChessPosition sourcePosition,
            ChessPosition targetPosition) {

        Position source = sourcePosition.toPosition();
        Position target = targetPosition.toPosition();

        validateSourcePosition(source);
        validateTargetPosition(source, target);

        ChessPiece previousEnPassantVulnerable = enPassantVulnerable;

        Piece capturedPiece = makeMove(source, target);

        if (testCheck(currentPlayer)) {

            undoMovie(source, target, capturedPiece);

            enPassantVulnerable = previousEnPassantVulnerable;

            throw new ChessException("You can not put yourself in check");
        }

        ChessPiece movedPiece = (ChessPiece) board.piece(target);
        
        //Special  Move: Promotion
        promoted = null;
        if (movedPiece instanceof Pawn) {
        	if(movedPiece.getColor() == Color.WHITE && target.getRow() == 0 || (movedPiece.getColor() == Color.BLACK && target.getRow() == 7)){
        		promoted = (ChessPiece)board.piece(target);
        		promoted = replacePromotedPiece("Q");
        	}
        }

        // Special Move: En Passant
        if (movedPiece instanceof Pawn &&
            Math.abs(target.getRow() - source.getRow()) == 2) {

            enPassantVulnerable = movedPiece;
        }
        else {
            enPassantVulnerable = null;
        }

        check = testCheck(opponent(currentPlayer));

        if (testCheckMate(opponent(currentPlayer))) {
            checkmate = true;
        }
        else {
            nextTurn();
        }

        return (ChessPiece) capturedPiece;
    }
    
    public ChessPiece replacePromotedPiece (String type) {
    	if (promoted == null) {
    		throw new IllegalStateException("There is no piece to be Promoted ");   		
    	}
    	if (!type.equals("B") && !type.equals("N") && !type.equals("R") & !type.equals("Q") ) {
    		throw new InvalidParameterException("Invalid type for promotion");
    	}
    	
    	Position pos = promoted.getChessPosition().toPosition();
    	Piece p = board.removePiece(pos);
    	piecesOnTheBoard.remove(p);
    	
    	ChessPiece newPiece = newPiece (type,promoted.getColor());
    	board.placePiece(newPiece,pos);
    	piecesOnTheBoard.add(newPiece);
    	
    	return newPiece;
    	
    }
    
    private ChessPiece newPiece(String type , Color color) {
    	if (type.equals("B")) return new Bishop (board,color);
    	if (type.equals("N")) return new Knight (board,color);
        return new Rook (board,color);
    }

    private Piece makeMove(Position source, Position target) {

        enPassantCapturePosition = null;

        ChessPiece p = (ChessPiece) board.removePiece(source);

        p.increaseMoveCount();

        Piece capturedPiece = board.removePiece(target);

        // Special Move: En Passant
        if (p instanceof Pawn &&
            source.getColumn() != target.getColumn() &&
            capturedPiece == null) {

            Position pawnPosition;

            if (p.getColor() == Color.WHITE) {
                pawnPosition = new Position(
                    target.getRow() + 1,
                    target.getColumn()
                );
            }
            else {
                pawnPosition = new Position(
                    target.getRow() - 1,
                    target.getColumn()
                );
            }

            if (board.piece(pawnPosition) == enPassantVulnerable) {

                capturedPiece = board.removePiece(pawnPosition);

                enPassantCapturePosition = pawnPosition;
            }
        }

        board.placePiece(p, target);

        if (capturedPiece != null) {
            piecesOnTheBoard.remove(capturedPiece);
            capturedPieces.add(capturedPiece);
        }

        // Special Move: Castling Kingside
        if (p instanceof King &&
            target.getColumn() == source.getColumn() + 2) {

            Position sourceT = new Position(
                source.getRow(),
                source.getColumn() + 3
            );

            Position targetT = new Position(
                source.getRow(),
                source.getColumn() + 1
            );

            ChessPiece rook = (ChessPiece) board.removePiece(sourceT);

            board.placePiece(rook, targetT);

            rook.increaseMoveCount();
        }

        // Special Move: Castling Queenside
        if (p instanceof King &&
            target.getColumn() == source.getColumn() - 2) {

            Position sourceT = new Position(
                source.getRow(),
                source.getColumn() - 4
            );

            Position targetT = new Position(
                source.getRow(),
                source.getColumn() - 1
            );

            ChessPiece rook = (ChessPiece) board.removePiece(sourceT);

            board.placePiece(rook, targetT);

            rook.increaseMoveCount();
        }

        return capturedPiece;
    }

    private void undoMovie(
            Position source,
            Position target,
            Piece capturedPiece) {

        ChessPiece p = (ChessPiece) board.removePiece(target);

        p.decreaseMoveCount();

        board.placePiece(p, source);

        if (capturedPiece != null) {

            Position capturedPosition = target;

            // Restore En Passant capture
            if (enPassantCapturePosition != null) {
                capturedPosition = enPassantCapturePosition;
            }

            board.placePiece(capturedPiece, capturedPosition);

            capturedPieces.remove(capturedPiece);
            piecesOnTheBoard.add(capturedPiece);
        }

        // Undo Castling Kingside
        if (p instanceof King &&
            target.getColumn() == source.getColumn() + 2) {

            Position sourceT = new Position(
                source.getRow(),
                source.getColumn() + 3
            );

            Position targetT = new Position(
                source.getRow(),
                source.getColumn() + 1
            );

            ChessPiece rook = (ChessPiece) board.removePiece(targetT);

            board.placePiece(rook, sourceT);

            rook.decreaseMoveCount();
        }

        // Undo Castling Queenside
        if (p instanceof King &&
            target.getColumn() == source.getColumn() - 2) {

            Position sourceT = new Position(
                source.getRow(),
                source.getColumn() - 4
            );

            Position targetT = new Position(
                source.getRow(),
                source.getColumn() - 1
            );

            ChessPiece rook = (ChessPiece) board.removePiece(targetT);

            board.placePiece(rook, sourceT);

            rook.decreaseMoveCount();
        }

        enPassantCapturePosition = null;
    }

    private void validateSourcePosition(Position position) {

        if (!board.thereIsAPiece(position)) {
            throw new ChessException("There is no piece on source position");
        }

        if (currentPlayer != ((ChessPiece) board.piece(position)).getColor()) {
            throw new ChessException("The chosen piece is not yours");
        }

        if (!board.piece(position).isThereAnyPossibleMoves()) {
            throw new ChessException("There is no possible moves for the chosen piece");
        }
    }

    private void validateTargetPosition(Position source, Position target) {

        if (!board.piece(source).possibleMoves(target)) {
            throw new ChessException("The chosen piece can't move to target position");
        }
    }

    private void nextTurn() {

        turn++;

        currentPlayer = (currentPlayer == Color.WHITE)
                ? Color.BLACK
                : Color.WHITE;
    }

    private void placeNewPiece(char column, int row, ChessPiece piece) {

        board.placePiece(
            piece,
            new ChessPosition(column, row).toPosition()
        );

        piecesOnTheBoard.add(piece);
    }

    private Color opponent(Color color) {

        return (color == Color.WHITE)
                ? Color.BLACK
                : Color.WHITE;
    }

    private ChessPiece king(Color color) {

        List<Piece> list = piecesOnTheBoard.stream()
            .filter(x -> ((ChessPiece) x).getColor() == color)
            .collect(Collectors.toList());

        for (Piece p : list) {

            if (p instanceof King) {
                return (ChessPiece) p;
            }
        }

        throw new IllegalStateException(
            "There is no " + color + " King on the board"
        );
    }

    private boolean testCheck(Color color) {

        Position kingPosition = king(color)
            .getChessPosition()
            .toPosition();

        List<Piece> opponentPiece = piecesOnTheBoard.stream()
            .filter(x -> ((ChessPiece) x).getColor() == opponent(color))
            .collect(Collectors.toList());

        for (Piece p : opponentPiece) {

            boolean[][] mat = p.possibleMoves();

            if (mat[kingPosition.getRow()][kingPosition.getColumn()]) {
                return true;
            }
        }

        return false;
    }

    private boolean testCheckMate(Color color) {

        if (!testCheck(color)) {
            return false;
        }

        List<Piece> list = piecesOnTheBoard.stream()
            .filter(x -> ((ChessPiece) x).getColor() == color)
            .collect(Collectors.toList());

        for (Piece p : list) {

            boolean[][] mat = p.possibleMoves();

            for (int i = 0; i < board.getRows(); i++) {

                for (int j = 0; j < board.getColumns(); j++) {

                    if (mat[i][j]) {

                        Position source = ((ChessPiece) p)
                            .getChessPosition()
                            .toPosition();

                        Position target = new Position(i, j);

                        Piece capturedPiece = makeMove(source, target);

                        boolean testCheck = testCheck(color);

                        undoMovie(source, target, capturedPiece);

                        if (!testCheck) {
                            return false;
                        }
                    }
                }
            }
        }

        return true;
    }

    private void initialSetup() {

        // White Pieces
        placeNewPiece('a', 1, new Rook(board, Color.WHITE));
        placeNewPiece('b', 1, new Knight(board, Color.WHITE));
        placeNewPiece('c', 1, new Bishop(board, Color.WHITE));
        placeNewPiece('d', 1, new Queen(board, Color.WHITE));
        placeNewPiece('e', 1, new King(board, Color.WHITE, this));
        placeNewPiece('f', 1, new Bishop(board, Color.WHITE));
        placeNewPiece('g', 1, new Knight(board, Color.WHITE));
        placeNewPiece('h', 1, new Rook(board, Color.WHITE));

        for (char c = 'a'; c <= 'h'; c++) {
            placeNewPiece(c, 2, new Pawn(board, Color.WHITE, this));
        }

        // Black Pieces
        placeNewPiece('a', 8, new Rook(board, Color.BLACK));
        placeNewPiece('b', 8, new Knight(board, Color.BLACK));
        placeNewPiece('c', 8, new Bishop(board, Color.BLACK));
        placeNewPiece('d', 8, new Queen(board, Color.BLACK));
        placeNewPiece('e', 8, new King(board, Color.BLACK, this));
        placeNewPiece('f', 8, new Bishop(board, Color.BLACK));
        placeNewPiece('g', 8, new Knight(board, Color.BLACK));
        placeNewPiece('h', 8, new Rook(board, Color.BLACK));

        for (char c = 'a'; c <= 'h'; c++) {
            placeNewPiece(c, 7, new Pawn(board, Color.BLACK, this));
        }
    }
}
