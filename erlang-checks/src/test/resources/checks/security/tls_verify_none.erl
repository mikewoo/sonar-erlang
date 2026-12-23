-module(tls_verify_none).
-export([f/1, g/2, h/2, i/1, j/1, k/0]).

f(H) ->
    ssl:connect(H, 443, [{verify, verify_none}]),
    httpc:request(get, {"https://x", []}, [{ssl, [{verify, verify_peer}]}], []),
    #{verify => verify_none}.

g(#{verify := verify_none}, Opts) ->
    case Opts of
        [{verify, verify_none}] -> insecure;
        _ -> Opts#{verify := verify_none}
    end;
g(_, Opts) when Opts =:= [{verify, verify_none}] ->
    F = fun({verify, verify_none}) -> no; (_) -> [{verify, verify_none}] end,
    F(Opts).

h(Opts, Socket) ->
    fast_tls:tcp_to_tls(Socket, [verify_none | Opts]),
    ssl:connect("h", 443, [verify_none, {cacerts, []}]),
    [verify_none],
    [verify_peer],
    verify_none,
    case Opts of
        [verify_none | Rest] -> Rest;
        _ -> [verify_peer | Opts]
    end.

i([verify_none, {verify, verify_peer}]) -> ok;
i(_) -> ok.

j(Opts) ->
    F = fun([verify_none]) -> no; ([verify_peer | _]) -> ok end,
    F(Opts).

k() ->
    [verify_peer, verify_none].
