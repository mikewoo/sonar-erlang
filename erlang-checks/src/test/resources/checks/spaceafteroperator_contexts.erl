-module(spaceafteroperator_contexts).

-export([arity_ref/1, bad_spacing/1, unary_minus/1]).

-export_type([t/0]).
-compile({inline, [arity_ref/1]}).
-optional_callbacks([validate_mnesia_backup/1]).
-type t() :: ok.

-define(F(NAME), fun ?MODULE:NAME/1).

arity_ref(V) ->
    F = ?F(arity_ref),
    V - F.

bad_spacing(A) ->
    A-1.

unary_minus(A) ->
    -A.

binary_pattern(Bin) ->
    <<X:8/binary, Y:16/integer-little>> = Bin,
    {X, Y}.

multi_line(A) ->
    C = A +
        1,
    C.
