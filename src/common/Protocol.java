package common;

import java.io.Serializable;

public class Protocol implements Serializable {
    private static final long serialVersionUID = 1L;

    public enum Action {
        ADD, UPDATE, DELETE, GET_ALL
    }

    public static class Request implements Serializable {
        private static final long serialVersionUID = 1L;
        private Action action;
        private ClientRecord client;

        public Request(Action action, ClientRecord client) {
            this.action = action;
            this.client = client;
        }

        public Action getAction() { return action; }
        public ClientRecord getClient() { return client; }
    }

    public static class Response implements Serializable {
        private static final long serialVersionUID = 1L;
        private boolean success;
        private String message;
        private Object data;

        public Response(boolean success, String message) {
            this.success = success;
            this.message = message;
        }

        public Response(boolean success, String message, Object data) {
            this.success = success;
            this.message = message;
            this.data = data;
        }

        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public Object getData() { return data; }
    }
}
