# 연결은 받지만 응답하지 않는 가짜 서버(시간 초과 재현용). 사용: python slow_server.py 11998
import socket, sys, threading, time
s = socket.socket(); s.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
s.bind(("127.0.0.1", int(sys.argv[1]))); s.listen(8)
def hold(c):
    time.sleep(120); c.close()
while True:
    c, _ = s.accept(); threading.Thread(target=hold, args=(c,), daemon=True).start()
