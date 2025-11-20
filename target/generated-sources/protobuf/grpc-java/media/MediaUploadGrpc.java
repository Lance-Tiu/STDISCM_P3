package media;

import static io.grpc.MethodDescriptor.generateFullMethodName;

/**
 */
@javax.annotation.Generated(
    value = "by gRPC proto compiler (version 1.63.0)",
    comments = "Source: media.proto")
@io.grpc.stub.annotations.GrpcGenerated
public final class MediaUploadGrpc {

  private MediaUploadGrpc() {}

  public static final java.lang.String SERVICE_NAME = "media.MediaUpload";

  // Static method descriptors that strictly reflect the proto.
  private static volatile io.grpc.MethodDescriptor<media.Media.ReserveRequest,
      media.Media.ReserveReply> getReserveSlotMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "ReserveSlot",
      requestType = media.Media.ReserveRequest.class,
      responseType = media.Media.ReserveReply.class,
      methodType = io.grpc.MethodDescriptor.MethodType.UNARY)
  public static io.grpc.MethodDescriptor<media.Media.ReserveRequest,
      media.Media.ReserveReply> getReserveSlotMethod() {
    io.grpc.MethodDescriptor<media.Media.ReserveRequest, media.Media.ReserveReply> getReserveSlotMethod;
    if ((getReserveSlotMethod = MediaUploadGrpc.getReserveSlotMethod) == null) {
      synchronized (MediaUploadGrpc.class) {
        if ((getReserveSlotMethod = MediaUploadGrpc.getReserveSlotMethod) == null) {
          MediaUploadGrpc.getReserveSlotMethod = getReserveSlotMethod =
              io.grpc.MethodDescriptor.<media.Media.ReserveRequest, media.Media.ReserveReply>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.UNARY)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "ReserveSlot"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  media.Media.ReserveRequest.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  media.Media.ReserveReply.getDefaultInstance()))
              .setSchemaDescriptor(new MediaUploadMethodDescriptorSupplier("ReserveSlot"))
              .build();
        }
      }
    }
    return getReserveSlotMethod;
  }

  private static volatile io.grpc.MethodDescriptor<media.Media.UploadChunk,
      media.Media.UploadResponse> getUploadVideoMethod;

  @io.grpc.stub.annotations.RpcMethod(
      fullMethodName = SERVICE_NAME + '/' + "UploadVideo",
      requestType = media.Media.UploadChunk.class,
      responseType = media.Media.UploadResponse.class,
      methodType = io.grpc.MethodDescriptor.MethodType.CLIENT_STREAMING)
  public static io.grpc.MethodDescriptor<media.Media.UploadChunk,
      media.Media.UploadResponse> getUploadVideoMethod() {
    io.grpc.MethodDescriptor<media.Media.UploadChunk, media.Media.UploadResponse> getUploadVideoMethod;
    if ((getUploadVideoMethod = MediaUploadGrpc.getUploadVideoMethod) == null) {
      synchronized (MediaUploadGrpc.class) {
        if ((getUploadVideoMethod = MediaUploadGrpc.getUploadVideoMethod) == null) {
          MediaUploadGrpc.getUploadVideoMethod = getUploadVideoMethod =
              io.grpc.MethodDescriptor.<media.Media.UploadChunk, media.Media.UploadResponse>newBuilder()
              .setType(io.grpc.MethodDescriptor.MethodType.CLIENT_STREAMING)
              .setFullMethodName(generateFullMethodName(SERVICE_NAME, "UploadVideo"))
              .setSampledToLocalTracing(true)
              .setRequestMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  media.Media.UploadChunk.getDefaultInstance()))
              .setResponseMarshaller(io.grpc.protobuf.ProtoUtils.marshaller(
                  media.Media.UploadResponse.getDefaultInstance()))
              .setSchemaDescriptor(new MediaUploadMethodDescriptorSupplier("UploadVideo"))
              .build();
        }
      }
    }
    return getUploadVideoMethod;
  }

  /**
   * Creates a new async stub that supports all call types for the service
   */
  public static MediaUploadStub newStub(io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MediaUploadStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MediaUploadStub>() {
        @java.lang.Override
        public MediaUploadStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MediaUploadStub(channel, callOptions);
        }
      };
    return MediaUploadStub.newStub(factory, channel);
  }

  /**
   * Creates a new blocking-style stub that supports unary and streaming output calls on the service
   */
  public static MediaUploadBlockingStub newBlockingStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MediaUploadBlockingStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MediaUploadBlockingStub>() {
        @java.lang.Override
        public MediaUploadBlockingStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MediaUploadBlockingStub(channel, callOptions);
        }
      };
    return MediaUploadBlockingStub.newStub(factory, channel);
  }

  /**
   * Creates a new ListenableFuture-style stub that supports unary calls on the service
   */
  public static MediaUploadFutureStub newFutureStub(
      io.grpc.Channel channel) {
    io.grpc.stub.AbstractStub.StubFactory<MediaUploadFutureStub> factory =
      new io.grpc.stub.AbstractStub.StubFactory<MediaUploadFutureStub>() {
        @java.lang.Override
        public MediaUploadFutureStub newStub(io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
          return new MediaUploadFutureStub(channel, callOptions);
        }
      };
    return MediaUploadFutureStub.newStub(factory, channel);
  }

  /**
   */
  public interface AsyncService {

    /**
     */
    default void reserveSlot(media.Media.ReserveRequest request,
        io.grpc.stub.StreamObserver<media.Media.ReserveReply> responseObserver) {
      io.grpc.stub.ServerCalls.asyncUnimplementedUnaryCall(getReserveSlotMethod(), responseObserver);
    }

    /**
     */
    default io.grpc.stub.StreamObserver<media.Media.UploadChunk> uploadVideo(
        io.grpc.stub.StreamObserver<media.Media.UploadResponse> responseObserver) {
      return io.grpc.stub.ServerCalls.asyncUnimplementedStreamingCall(getUploadVideoMethod(), responseObserver);
    }
  }

  /**
   * Base class for the server implementation of the service MediaUpload.
   */
  public static abstract class MediaUploadImplBase
      implements io.grpc.BindableService, AsyncService {

    @java.lang.Override public final io.grpc.ServerServiceDefinition bindService() {
      return MediaUploadGrpc.bindService(this);
    }
  }

  /**
   * A stub to allow clients to do asynchronous rpc calls to service MediaUpload.
   */
  public static final class MediaUploadStub
      extends io.grpc.stub.AbstractAsyncStub<MediaUploadStub> {
    private MediaUploadStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MediaUploadStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MediaUploadStub(channel, callOptions);
    }

    /**
     */
    public void reserveSlot(media.Media.ReserveRequest request,
        io.grpc.stub.StreamObserver<media.Media.ReserveReply> responseObserver) {
      io.grpc.stub.ClientCalls.asyncUnaryCall(
          getChannel().newCall(getReserveSlotMethod(), getCallOptions()), request, responseObserver);
    }

    /**
     */
    public io.grpc.stub.StreamObserver<media.Media.UploadChunk> uploadVideo(
        io.grpc.stub.StreamObserver<media.Media.UploadResponse> responseObserver) {
      return io.grpc.stub.ClientCalls.asyncClientStreamingCall(
          getChannel().newCall(getUploadVideoMethod(), getCallOptions()), responseObserver);
    }
  }

  /**
   * A stub to allow clients to do synchronous rpc calls to service MediaUpload.
   */
  public static final class MediaUploadBlockingStub
      extends io.grpc.stub.AbstractBlockingStub<MediaUploadBlockingStub> {
    private MediaUploadBlockingStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MediaUploadBlockingStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MediaUploadBlockingStub(channel, callOptions);
    }

    /**
     */
    public media.Media.ReserveReply reserveSlot(media.Media.ReserveRequest request) {
      return io.grpc.stub.ClientCalls.blockingUnaryCall(
          getChannel(), getReserveSlotMethod(), getCallOptions(), request);
    }
  }

  /**
   * A stub to allow clients to do ListenableFuture-style rpc calls to service MediaUpload.
   */
  public static final class MediaUploadFutureStub
      extends io.grpc.stub.AbstractFutureStub<MediaUploadFutureStub> {
    private MediaUploadFutureStub(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      super(channel, callOptions);
    }

    @java.lang.Override
    protected MediaUploadFutureStub build(
        io.grpc.Channel channel, io.grpc.CallOptions callOptions) {
      return new MediaUploadFutureStub(channel, callOptions);
    }

    /**
     */
    public com.google.common.util.concurrent.ListenableFuture<media.Media.ReserveReply> reserveSlot(
        media.Media.ReserveRequest request) {
      return io.grpc.stub.ClientCalls.futureUnaryCall(
          getChannel().newCall(getReserveSlotMethod(), getCallOptions()), request);
    }
  }

  private static final int METHODID_RESERVE_SLOT = 0;
  private static final int METHODID_UPLOAD_VIDEO = 1;

  private static final class MethodHandlers<Req, Resp> implements
      io.grpc.stub.ServerCalls.UnaryMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ServerStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.ClientStreamingMethod<Req, Resp>,
      io.grpc.stub.ServerCalls.BidiStreamingMethod<Req, Resp> {
    private final AsyncService serviceImpl;
    private final int methodId;

    MethodHandlers(AsyncService serviceImpl, int methodId) {
      this.serviceImpl = serviceImpl;
      this.methodId = methodId;
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public void invoke(Req request, io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_RESERVE_SLOT:
          serviceImpl.reserveSlot((media.Media.ReserveRequest) request,
              (io.grpc.stub.StreamObserver<media.Media.ReserveReply>) responseObserver);
          break;
        default:
          throw new AssertionError();
      }
    }

    @java.lang.Override
    @java.lang.SuppressWarnings("unchecked")
    public io.grpc.stub.StreamObserver<Req> invoke(
        io.grpc.stub.StreamObserver<Resp> responseObserver) {
      switch (methodId) {
        case METHODID_UPLOAD_VIDEO:
          return (io.grpc.stub.StreamObserver<Req>) serviceImpl.uploadVideo(
              (io.grpc.stub.StreamObserver<media.Media.UploadResponse>) responseObserver);
        default:
          throw new AssertionError();
      }
    }
  }

  public static final io.grpc.ServerServiceDefinition bindService(AsyncService service) {
    return io.grpc.ServerServiceDefinition.builder(getServiceDescriptor())
        .addMethod(
          getReserveSlotMethod(),
          io.grpc.stub.ServerCalls.asyncUnaryCall(
            new MethodHandlers<
              media.Media.ReserveRequest,
              media.Media.ReserveReply>(
                service, METHODID_RESERVE_SLOT)))
        .addMethod(
          getUploadVideoMethod(),
          io.grpc.stub.ServerCalls.asyncClientStreamingCall(
            new MethodHandlers<
              media.Media.UploadChunk,
              media.Media.UploadResponse>(
                service, METHODID_UPLOAD_VIDEO)))
        .build();
  }

  private static abstract class MediaUploadBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoFileDescriptorSupplier, io.grpc.protobuf.ProtoServiceDescriptorSupplier {
    MediaUploadBaseDescriptorSupplier() {}

    @java.lang.Override
    public com.google.protobuf.Descriptors.FileDescriptor getFileDescriptor() {
      return media.Media.getDescriptor();
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.ServiceDescriptor getServiceDescriptor() {
      return getFileDescriptor().findServiceByName("MediaUpload");
    }
  }

  private static final class MediaUploadFileDescriptorSupplier
      extends MediaUploadBaseDescriptorSupplier {
    MediaUploadFileDescriptorSupplier() {}
  }

  private static final class MediaUploadMethodDescriptorSupplier
      extends MediaUploadBaseDescriptorSupplier
      implements io.grpc.protobuf.ProtoMethodDescriptorSupplier {
    private final java.lang.String methodName;

    MediaUploadMethodDescriptorSupplier(java.lang.String methodName) {
      this.methodName = methodName;
    }

    @java.lang.Override
    public com.google.protobuf.Descriptors.MethodDescriptor getMethodDescriptor() {
      return getServiceDescriptor().findMethodByName(methodName);
    }
  }

  private static volatile io.grpc.ServiceDescriptor serviceDescriptor;

  public static io.grpc.ServiceDescriptor getServiceDescriptor() {
    io.grpc.ServiceDescriptor result = serviceDescriptor;
    if (result == null) {
      synchronized (MediaUploadGrpc.class) {
        result = serviceDescriptor;
        if (result == null) {
          serviceDescriptor = result = io.grpc.ServiceDescriptor.newBuilder(SERVICE_NAME)
              .setSchemaDescriptor(new MediaUploadFileDescriptorSupplier())
              .addMethod(getReserveSlotMethod())
              .addMethod(getUploadVideoMethod())
              .build();
        }
      }
    }
    return result;
  }
}
